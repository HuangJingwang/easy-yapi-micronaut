package com.itangcent.idea.plugin.rule

import com.intellij.ide.plugins.IdeaPluginDescriptor
import com.intellij.openapi.extensions.PluginId
import javax.script.ScriptEngine
import javax.script.ScriptEngineFactory
import javax.script.ScriptEngineManager

/**
 * Resolves JSR-223 [ScriptEngine] instances across IntelliJ IDEA versions where
 * scripting engines (especially Groovy) may live in the platform classloader,
 * the plugin classloader, `org.intellij.groovy`, or `com.intellij.groovy.scripting` (IDEA 2026.2+).
 */
object ScriptEngineResolver {

    private val GROOVY_PLUGIN_IDS = listOf(
        "com.intellij.groovy.scripting",
        "org.intellij.groovy"
    )

    private const val GROOVY_FACTORY_CLASS = "org.codehaus.groovy.jsr223.GroovyScriptEngineFactory"

    fun findEngine(
        scriptType: String,
        preferredClassLoader: ClassLoader? = ScriptEngineResolver::class.java.classLoader
    ): ScriptEngine? {
        if (scriptType.isBlank()) {
            return null
        }

        val loaders = collectCandidateClassLoaders(preferredClassLoader)

        for (loader in loaders) {
            findByManager(scriptType, loader)?.let { return it }
        }

        runCatching { ScriptEngineManager().getEngineByName(scriptType) }
            .getOrNull()
            ?.let { return it }

        if (isGroovyScriptType(scriptType)) {
            for (loader in loaders) {
                findGroovyFactoryEngine(loader)?.let { return it }
            }
        }

        return null
    }

    internal fun collectCandidateClassLoaders(preferredClassLoader: ClassLoader?): List<ClassLoader> {
        val loaders = LinkedHashSet<ClassLoader>()
        preferredClassLoader?.let { loaders.add(it) }
        Thread.currentThread().contextClassLoader?.let { loaders.add(it) }
        ScriptEngineResolver::class.java.classLoader?.let { loaders.add(it) }
        ScriptEngineManager::class.java.classLoader?.let { loaders.add(it) }

        for (pluginId in GROOVY_PLUGIN_IDS) {
            findPluginClassLoader(pluginId)?.let { loaders.add(it) }
        }

        return loaders.toList()
    }

    private fun findPluginClassLoader(pluginId: String): ClassLoader? {
        return runCatching {
            val id = PluginId.getId(pluginId)
            val coreClass = Class.forName("com.intellij.ide.plugins.PluginManagerCore")
            val getPlugin = coreClass.getMethod("getPlugin", PluginId::class.java)
            val descriptor = getPlugin.invoke(null, id) as? IdeaPluginDescriptor
            descriptor?.pluginClassLoader
        }.getOrNull()
    }

    private fun findByManager(scriptType: String, loader: ClassLoader): ScriptEngine? {
        return withContextClassLoader(loader) {
            runCatching { ScriptEngineManager(loader).getEngineByName(scriptType) }.getOrNull()
        }
    }

    private fun findGroovyFactoryEngine(loader: ClassLoader): ScriptEngine? {
        return withContextClassLoader(loader) {
            runCatching {
                val factoryClass = loader.loadClass(GROOVY_FACTORY_CLASS)
                val factory = factoryClass.getDeclaredConstructor().newInstance() as? ScriptEngineFactory
                factory?.scriptEngine
            }.getOrNull()
        }
    }

    private fun isGroovyScriptType(scriptType: String): Boolean {
        return scriptType.equals("groovy", ignoreCase = true)
    }

    private inline fun <T> withContextClassLoader(loader: ClassLoader, action: () -> T): T {
        val currentThread = Thread.currentThread()
        val previous = currentThread.contextClassLoader
        if (previous === loader) {
            return action()
        }
        return try {
            currentThread.contextClassLoader = loader
            action()
        } finally {
            currentThread.contextClassLoader = previous
        }
    }
}
