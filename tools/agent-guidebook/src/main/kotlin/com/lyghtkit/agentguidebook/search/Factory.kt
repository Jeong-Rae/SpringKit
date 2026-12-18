package com.lyghtkit.agentguidebook.search

import com.lyghtkit.agentguidebook.search.filesystem.FileSystemInputReader

object Factory {
  fun fileSystem(): SearchGuidelinesUseCase = SearchGuidelinesUseCase(FileSystemInputReader())
}
