package __LYGHTKIT_PACKAGE_NAME__.application.greeting.port

import __LYGHTKIT_PACKAGE_NAME__.domain.greeting.Greeting

fun interface GreetingPort {
  fun load(): Greeting
}
