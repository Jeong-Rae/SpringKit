fun <T> forCall(call: String, action: () -> T): T {
  val previous = id.get()
  id.set(call)
  try {
    return action()
  } finally {
    id.set(previous)
  }
}
