import componentSystem.Component
import componentSystem.ComponentFactory
import componentSystem.DefaultComponent
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.assertThrows
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ComponentFactoryTest {

    abstract class DummyFactoryComponent(isUserAdded: Boolean, vararg val params: String) : DefaultComponent(isUserAdded)

    class DummyFactoryComponent1(isUserAdded: Boolean, vararg params: String) : DummyFactoryComponent(isUserAdded, *params)
    class DummyFactoryComponent2(isUserAdded: Boolean, vararg params: String) : DummyFactoryComponent(isUserAdded, *params)
    class DummyFactoryComponent3(isUserAdded: Boolean, vararg params: String) : DummyFactoryComponent(isUserAdded, *params)

    val map = mapOf(
        Pair<String, KClass<out Component>>("component1", DummyFactoryComponent1::class),
        Pair<String, KClass<out Component>>("component2", DummyFactoryComponent2::class),
        Pair<String, KClass<out Component>>("component3", DummyFactoryComponent3::class)
    )

    @BeforeEach
    fun init() {
        ComponentFactory.resetClassRegistry()
    }

    @Nested
    inner class TestRegistrationAndDeregistration {

        @Test
        fun testRegistration() {
            for ((name, componentClass) in map) {
                assertTrue(ComponentFactory.registerClass(name, componentClass))
            }

            for ((name, componentClass) in map) {
                assertFalse(ComponentFactory.registerClass(name, componentClass))
            }

            assertEquals(map.size, ComponentFactory.classRegistry.size)

            for ((name, componentClass) in map) {
                assertNotNull(ComponentFactory.classRegistry[name])
                assertEquals(ComponentFactory.classRegistry[name], componentClass)
            }
        }

        @Test
        fun testDeregistration() {

            for ((name, componentClass) in map) {
                ComponentFactory.registerClass(name, componentClass)
            }

            for ((name, _) in map) {
                assertTrue(ComponentFactory.deregisterClass(name))
            }

            for ((name, _) in map) {
                assertFalse(ComponentFactory.deregisterClass(name))
            }

            assertEquals(0, ComponentFactory.classRegistry.size)
        }

        @Test
        fun testReset() {

            for ((name, componentClass) in map) {
                ComponentFactory.registerClass(name, componentClass)
            }

            ComponentFactory.resetClassRegistry()

            assertEquals(0, ComponentFactory.classRegistry.size)
        }
    }

    @Nested
    inner class TestComponentCreation {

        val componentName = "testName"

        @Test
        fun testThrowsIfNotRegistered() {

            val exception: IllegalStateException = assertThrows {
                ComponentFactory.createComponent(componentName, false)
            }

            assertEquals("$componentName has no corresponding component class", exception.message)

        }

        @Test
        fun testThrowsIfAbstract() {
            //Test for using Registry
            ComponentFactory.registerClass(componentName, Component::class)

            var exception: IllegalStateException = assertThrows {
                ComponentFactory.createComponent(componentName, false)
            }

            assertEquals("$componentName is linked to an abstract class or interface ${Component::class.simpleName}", exception.message)

            //Test for using Class
            exception = assertThrows {
                ComponentFactory.createComponent(Component::class, false)
            }

            assertEquals("${Component::class.simpleName} is abstract", exception.message)
        }


        @Test
        fun testThrowsIfNoConstructor() {

            val dummyObject = object : DefaultComponent(false) {}

            //Test for using Registry
            ComponentFactory.registerClass(componentName, dummyObject::class)

            var exception: IllegalStateException = assertThrows {
                ComponentFactory.createComponent(componentName, false)
            }

            assertEquals("$componentName has no primary constructor", exception.message)

            //Test for using Class
            exception = assertThrows {
                ComponentFactory.createComponent(dummyObject::class, false)
            }

            assertEquals("${dummyObject::class.simpleName} has no primary constructor", exception.message)
        }

        @Test
        fun testIfCorrectInstance() {

            //Test for using Registry
            for ((name, componentClass) in map) {
                ComponentFactory.registerClass(name, componentClass)
            }

            var isUserAdded = false

            for ((name, _) in map) {
                val component = ComponentFactory.createComponent(name, isUserAdded, "additional", "params")
                assertEquals(map[name], component::class)
                assertEquals(isUserAdded, component.isUserAdded)
                if (component is DummyFactoryComponent) assertArrayEquals(arrayOf("additional", "params"), component.params)
                isUserAdded = !isUserAdded
            }

            //Test for using Class
            for ((_, kClass) in map) {
                val component = ComponentFactory.createComponent(kClass, isUserAdded, "additional", "params")
                assertEquals(kClass, component::class)
                assertEquals(isUserAdded, component.isUserAdded)
                if (component is DummyFactoryComponent) assertArrayEquals(arrayOf("additional", "params"), component.params)
                isUserAdded = !isUserAdded
            }
        }
    }
}