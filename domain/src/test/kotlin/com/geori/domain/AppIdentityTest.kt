package com.geori.domain
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class AppIdentityTest { @Test fun `identity can be replaced through plain constructor`() { assertEquals("Test",AppIdentity("Test").title) } }
