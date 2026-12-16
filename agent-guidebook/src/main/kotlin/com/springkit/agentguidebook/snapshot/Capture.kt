package com.springkit.agentguidebook.snapshot

import com.springkit.agentguidebook.domain.*
import com.springkit.agentguidebook.provision.ProvisionRequest
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.time.Instant
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*

private object Snapshots : Table("guide_snapshot") {
  val key = text("snapshot_id")
  val payload = text("payload")
  override val primaryKey = PrimaryKey(key)
}

private object Events : Table("guide_observation") {
  val sequence = long("sequence").autoIncrement()
  val snapshot = text("snapshot_id").references(Snapshots.key)
  val session = text("session_hash")
  val sourceHash = text("source_hash")
  val observed = text("observed_at")
  val matched = bool("matched")
  val provided = bool("provided")
  override val primaryKey = PrimaryKey(sequence)

  init {
    index(false, session, sourceHash)
  }
}

// A committed snapshot is the durable queue entry. Evaluation never runs in this transaction.
internal class Capture
private constructor(
    private val root: Path,
    private val sessionHash: String,
    private val allowed: Set<String>,
) {
  private data class Hit(
      val key: String,
      val payload: String,
      val rule: GuidelineId,
      val source: String,
      val time: String,
  )

  private val hits = mutableListOf<Hit>()
  private val repeated = mutableSetOf<String>()

  private fun sourceKey(source: SourceFile) =
      digest(source.filepath.toString() + "\u0000" + source.content)

  fun cached(source: SourceFile) {
    repeated.add(sourceKey(source))
  }

  fun matched(evidence: MatchEvidence) {
    val now = Instant.now().toString()
    val snapshot =
        try {
          Snapshot.from(root, evidence)
        } catch (_: java.io.IOException) {
          null
        } ?: return
    val payload = snapshot.payload()
    val id = digest(payload)
    if (id in allowed)
        hits.add(Hit(id, payload, evidence.guideline.id, sourceKey(evidence.source), now))
  }

  fun save(provided: List<MatchedGuideline>) {
    if (hits.isEmpty() && repeated.isEmpty()) return
    for (hit in hits) {
      Snapshots.insertIgnore {
        it[key] = hit.key
        it[payload] = hit.payload
      }
      record(hit.key, hit.source, hit.time, true, provided.any { it.id == hit.rule })
    }
    for (key in repeated) {
      val previous =
          Events.select(Events.snapshot)
              .where {
                (Events.session eq sessionHash) and
                    (Events.sourceHash eq key) and
                    (Events.matched eq true)
              }
              .withDistinct()
              .map { it[Events.snapshot] }
      previous.filter(allowed::contains).forEach {
        record(it, key, Instant.now().toString(), false, false)
      }
    }
  }

  private fun record(
      id: String,
      sourceKey: String,
      time: String,
      actual: Boolean,
      delivered: Boolean,
  ) {
    Events.insert {
      it[snapshot] = id
      it[session] = sessionHash
      it[sourceHash] = sourceKey
      it[observed] = time
      it[matched] = actual
      it[provided] = delivered
    }
  }

  companion object {
    // SchemaUtils.create may commit. Finish all DDL before recording any review.
    fun initializeSchema(database: Path) {
      if (Files.isRegularFile(database.resolveSibling("snapshot-approval.json"))) {
        SchemaUtils.create(Snapshots, Events)
      }
    }

    fun open(database: Path, request: ProvisionRequest): Capture? {
      if (System.getenv("GUIDEBOOK_EVALUATOR") == "1") return null
      val dir = database.toAbsolutePath().parent
      val file = dir.resolve("snapshot-approval.json")
      if (!Files.isRegularFile(file)) return null
      return runCatching {
            require(
                dir.toRealPath() == dir &&
                    file.toRealPath() == file &&
                    database.toRealPath() == database.toAbsolutePath()
            )
            require(
                Files.getOwner(dir).name == System.getProperty("user.name") &&
                    Files.getOwner(file) == Files.getOwner(dir)
            )
            require(
                Files.getPosixFilePermissions(dir) == PosixFilePermissions.fromString("rwx------")
            )
            require(
                Files.getPosixFilePermissions(file) == PosixFilePermissions.fromString("rw-------")
            )
            val approval = Json.decodeFromString<Approval>(Files.readString(file))
            val root = request.cwd.toRealPath()
            if (root.toString() != approval.root || approval.cases.isEmpty()) return null
            Capture(root, digest(request.sessionId.value), approval.cases.map { it.id }.toSet())
          }
          .getOrNull()
    }
  }
}
