package __LYGHTKIT_PACKAGE_NAME__.infrastructure.greeting

import __LYGHTKIT_PACKAGE_NAME__.application.greeting.port.GreetingPort
import __LYGHTKIT_PACKAGE_NAME__.domain.greeting.Greeting

class DefaultGreetingPort : GreetingPort {
  override fun load(): Greeting = Greeting("Hello, LyghtKit!")
}
