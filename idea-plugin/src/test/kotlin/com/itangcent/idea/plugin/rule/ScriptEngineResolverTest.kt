package com.itangcent.idea.plugin.rule

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

internal class ScriptEngineResolverTest {

    @Test
    fun `finds groovy engine and evaluates script`() {
        val engine = ScriptEngineResolver.findEngine("groovy", javaClass.classLoader)
        assertNotNull(engine, "Expected Groovy JSR-223 ScriptEngine to be resolved")
        assertEquals(3, engine!!.eval("1 + 2"))
    }

    @Test
    fun `finds groovy engine even when context classloader is null or isolated`() {
        val thread = Thread.currentThread()
        val previous = thread.contextClassLoader
        try {
            thread.contextClassLoader = null
            val engineWithNullTccl = ScriptEngineResolver.findEngine("groovy", javaClass.classLoader)
            assertNotNull(engineWithNullTccl)
            assertEquals(42, engineWithNullTccl!!.eval("6 * 7"))
            assertNull(thread.contextClassLoader, "Original null TCCL must be restored")

            val emptyLoader = object : ClassLoader(null) {}
            thread.contextClassLoader = emptyLoader
            val engineWithEmptyTccl = ScriptEngineResolver.findEngine("groovy", emptyLoader)
            assertNotNull(engineWithEmptyTccl)
            assertEquals("ok", engineWithEmptyTccl!!.eval("'o' + 'k'"))
            assertEquals(emptyLoader, thread.contextClassLoader, "Original TCCL must be restored")
        } finally {
            thread.contextClassLoader = previous
        }
    }

    @Test
    fun `returns null cleanly for unknown or blank script engine`() {
        assertNull(ScriptEngineResolver.findEngine(""))
        assertNull(ScriptEngineResolver.findEngine("   "))
        assertNull(ScriptEngineResolver.findEngine("non-existent-script-engine"))
    }
}
