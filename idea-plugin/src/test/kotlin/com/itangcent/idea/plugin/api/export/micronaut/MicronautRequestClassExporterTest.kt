package com.itangcent.idea.plugin.api.export.micronaut

import com.google.inject.Inject
import com.intellij.psi.PsiClass
import com.itangcent.common.constant.HttpMethod
import com.itangcent.common.model.Request
import com.itangcent.debug.LoggerCollector
import com.itangcent.idea.plugin.api.export.ExportChannel
import com.itangcent.idea.plugin.api.export.ExportDoc
import com.itangcent.idea.plugin.api.export.condition.markAsSimple
import com.itangcent.idea.plugin.api.export.core.ClassExporter
import com.itangcent.idea.plugin.api.export.core.requestOnly
import com.itangcent.idea.plugin.settings.SettingBinder
import com.itangcent.idea.plugin.settings.Settings
import com.itangcent.idea.utils.CustomizedPsiClassHelper
import com.itangcent.idea.utils.RuleComputeListenerRegistry
import com.itangcent.intellij.config.rule.RuleComputeListener
import com.itangcent.intellij.context.ActionContextBuilder
import com.itangcent.intellij.extend.guice.singleton
import com.itangcent.intellij.extend.guice.with
import com.itangcent.intellij.extend.withBoundary
import com.itangcent.intellij.jvm.PsiClassHelper
import com.itangcent.intellij.logger.Logger
import com.itangcent.mock.SettingBinderAdaptor
import com.itangcent.testFramework.PluginContextLightCodeInsightFixtureTestCase
import java.util.*

internal abstract class MicronautRequestClassExporterBaseTest : PluginContextLightCodeInsightFixtureTestCase() {

    @Inject
    protected lateinit var classExporter: ClassExporter

    @Inject
    protected lateinit var controllerAnnotationResolver: MicronautControllerAnnotationResolver

    protected lateinit var micronautUserCtrl: PsiClass
    protected lateinit var customMicronautCtrl: PsiClass
    protected lateinit var plainModelClass: PsiClass

    protected val settings = Settings()

    override fun beforeBind() {
        super.beforeBind()
        loadSource(Object::class)
        loadSource(Void::class)
        loadSource(java.lang.String::class)
        loadSource(java.lang.Integer::class)
        loadSource(java.lang.Long::class)
        loadFile("micronaut/Controller.java")
        loadFile("micronaut/Get.java")
        loadFile("micronaut/Post.java")
        loadFile("micronaut/Body.java")
        loadFile("micronaut/Header.java")
        loadFile("micronaut/PathVariable.java")
        loadFile("micronaut/QueryValue.java")
        loadFile("annotation/MyMicronautController.java")
        micronautUserCtrl = loadClass("api/MicronautUserCtrl.java")!!
        customMicronautCtrl = loadClass("api/CustomMicronautCtrl.java")!!
        plainModelClass = loadClass("model/UserInfo.java")!!
        LoggerCollector.getLog()
    }

    override fun bind(builder: ActionContextBuilder) {
        super.bind(builder)
        builder.bind(Logger::class) { it.with(LoggerCollector::class).singleton() }
        builder.bind(SettingBinder::class) { it.toInstance(SettingBinderAdaptor(settings)) }
        builder.bind(PsiClassHelper::class) { it.with(CustomizedPsiClassHelper::class).singleton() }
        builder.bind(RuleComputeListener::class) { it.with(RuleComputeListenerRegistry::class).singleton() }
        builder.bindInstance(ExportDoc::class, ExportDoc.of("request", "methodDoc"))
    }
}

/**
 * Regression tests for Micronaut controller detection and full export via SPI DefaultClassExporter.
 */
internal class MicronautRequestClassExporterTest : MicronautRequestClassExporterBaseTest() {

    fun testControllerAnnotationDetection() {
        assertTrue(
            "Direct @Controller class should be recognized",
            controllerAnnotationResolver.hasControllerAnnotation(micronautUserCtrl)
        )
        assertTrue(
            "Meta-annotated @MyMicronautController class should be recognized",
            controllerAnnotationResolver.hasControllerAnnotation(customMicronautCtrl)
        )
        assertFalse(
            "Plain model class should not be recognized as Micronaut controller",
            controllerAnnotationResolver.hasControllerAnnotation(plainModelClass)
        )
    }

    fun testFullExportMicronautController() {
        val requests = Collections.synchronizedList(ArrayList<Request>())
        var exported = false
        actionContext.withBoundary {
            exported = classExporter.export(micronautUserCtrl, requestOnly { requests.add(it) })
        }

        assertTrue("Micronaut controller should be handled by full exporter", exported)
        assertEquals("Only @Get and @Post methods should be exported", 2, requests.size)

        val getUser = requests.find { it.method == HttpMethod.GET }
        assertNotNull("Expected GET endpoint", getUser)
        assertEquals("/api/users/{id}", getUser!!.path?.toString())
        assertEquals(listOf("id"), getUser.paths?.map { it.name })
        assertEquals(listOf("X-Token"), getUser.headers?.map { it.name })
        assertEquals(listOf("lang"), getUser.querys?.map { it.name })

        val createUser = requests.find { it.method == HttpMethod.POST }
        assertNotNull("Expected POST endpoint", createUser)
        assertEquals("/api/users/create", createUser!!.path?.toString())
        assertNotNull("Expected @Body payload", createUser.body)
    }

    fun testFullExportCustomMetaController() {
        val requests = Collections.synchronizedList(ArrayList<Request>())
        var exported = false
        actionContext.withBoundary {
            exported = classExporter.export(customMicronautCtrl, requestOnly { requests.add(it) })
        }

        assertTrue("Meta-annotated Micronaut controller should be exported", exported)
        assertEquals(1, requests.size)
        assertEquals(HttpMethod.GET, requests[0].method)
        assertEquals("/health", requests[0].path?.toString())
    }
}

/**
 * Regression test for SimpleMicronautRequestClassExporter used by SuvExportAction (Ctrl+E / Alt+Shift+E).
 */
internal class SimpleMicronautRequestClassExporterTest : MicronautRequestClassExporterBaseTest() {

    override fun bind(builder: ActionContextBuilder) {
        super.bind(builder)
        builder.markAsSimple()
    }

    fun testSimpleExportMicronautController() {
        val requests = Collections.synchronizedList(ArrayList<Request>())
        var exported = false
        actionContext.withBoundary {
            exported = classExporter.export(micronautUserCtrl, requestOnly { requests.add(it) })
        }

        assertTrue("Simple Micronaut exporter should handle @Controller class", exported)
        assertEquals("Simple export should only include mapped endpoint methods", 2, requests.size)
        val names = requests.map { it.name }.toSet()
        assertTrue(names.any { it?.contains("Get user detail") == true })
        assertTrue(names.any { it?.contains("Create user") == true })
    }
}

/**
 * Regression test for YapiMicronautRequestClassExporter SPI registration.
 */
internal class YapiMicronautRequestClassExporterTest : MicronautRequestClassExporterBaseTest() {

    override fun bind(builder: ActionContextBuilder) {
        super.bind(builder)
        builder.bindInstance(ExportChannel::class, ExportChannel.of("yapi"))
    }

    fun testYapiChannelExportMicronautController() {
        val requests = Collections.synchronizedList(ArrayList<Request>())
        var exported = false
        actionContext.withBoundary {
            exported = classExporter.export(micronautUserCtrl, requestOnly { requests.add(it) })
        }

        assertTrue("Yapi Micronaut exporter should handle @Controller class", exported)
        assertEquals(2, requests.size)
    }
}
