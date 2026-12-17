package io.springkit.workflow.change;

import io.springkit.workflow.infra.Workspace;
import java.nio.file.Files;

public record IssueChangeId(Workspace workspace) {
  public String execute() throws Exception {
    var prefix = workspace.config.changePrefix();
    var sequence = workspace.dir.resolve(prefix + ".sequence");
    long last = Files.exists(sequence) ? Long.parseLong(Files.readString(sequence).strip()) : 0;
    for (var change : workspace.all()) {
      if (!change.id().startsWith(prefix)) continue;
      var suffix = change.id().substring(prefix.length());
      if (suffix.matches("[0-9]+")) last = Math.max(last, Long.parseLong(suffix));
    }
    long next = Math.incrementExact(last);
    Files.writeString(sequence, Long.toString(next));
    return prefix + next;
  }
}
