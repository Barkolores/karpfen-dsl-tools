import componentSystem.Component
import componentSystem.ComponentFactory
import componentSystem.ComponentRegistry
import componentSystem.DefaultComponent
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.assertThrows
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue


class ComponentRegistryTest {

    open class DummyComponent(override val dependencies: Set<KClass<out Component>>, isUserAdded: Boolean) : DefaultComponent(isUserAdded)

    lateinit var registry: ComponentRegistry

    @BeforeEach
    fun init() {
        registry = ComponentRegistry()

    }

    @Test
    fun testRequestComponentUpdate() {
        assertTrue(registry.requestComponentUpdate())
        assertFalse(registry.requestComponentUpdate())

        registry.unlockComponentUpdate()

        assertTrue(registry.requestComponentUpdate())
    }

    @Test
    fun testIndependentComponents() {
        val components = arrayOf<Component>(
            object : DummyComponent(setOf(), true) {},
            object : DummyComponent(setOf(), false) {},
            object : DummyComponent(setOf(), false) {},
        )

        for (component in components) {
            assertTrue(registry.addComponent(component))
            assertFalse(registry.addComponent(component))
        }

        for (component in components) {
            assertEquals(0, component.dependants.size)
        }

        for (i in components.size downTo 1) {
            assertEquals(i, registry.componentRegistry.size)
            assertTrue(registry.removeComponent(components[i - 1]))
            assertFalse(registry.removeComponent(components[i - 1]))
        }
    }

    @Test
    fun testDependentComponents() {
        /* A visualization of the Dependency Tree (Top -> Down = Independent -> Dependent)
        Dependencies marked with || are added by user

           |Com.A|
             / \
            /   \
           /     \
        Com.B   Com.C   Com.D
          |        \     /
          |         \   /
          |          \ /
        Com.E       Com.F
           \         / \
            \       /   \
             \     /     \
             |Com.G|   |Com.H| */

        class ComA(isUserAdded: Boolean) : DummyComponent(setOf(), isUserAdded)
        class ComB(isUserAdded: Boolean) : DummyComponent(setOf(ComA::class), isUserAdded)
        class ComC(isUserAdded: Boolean) : DummyComponent(setOf(ComA::class), isUserAdded)
        class ComD(isUserAdded: Boolean) : DummyComponent(setOf(), isUserAdded)
        class ComE(isUserAdded: Boolean) : DummyComponent(setOf(ComB::class), isUserAdded)
        class ComF(isUserAdded: Boolean) : DummyComponent(setOf(ComC::class, ComD::class), isUserAdded)
        class ComG(isUserAdded: Boolean) : DummyComponent(setOf(ComE::class, ComF::class), isUserAdded)
        class ComH(isUserAdded: Boolean) : DummyComponent(setOf(ComF::class), isUserAdded)

        ComponentFactory.registerClass("A", ComA::class)
        ComponentFactory.registerClass("B", ComB::class)
        ComponentFactory.registerClass("C", ComC::class)
        ComponentFactory.registerClass("D", ComD::class)
        ComponentFactory.registerClass("E", ComE::class)
        ComponentFactory.registerClass("F", ComF::class)
        ComponentFactory.registerClass("G", ComG::class)
        ComponentFactory.registerClass("H", ComH::class)


        val comA = ComA(true)
        val comG = ComG(true)
        val comH = ComH(true)

        fun generateDependencyTree() {
            //Simulate addition of A, G, H
            registry.addComponent(comA)
            registry.addComponent(comG)
            registry.addComponent(comH)

            //Check if Dependency tree is correct
            assertEquals(setOf<KClass<out Component>>(ComA::class, ComB::class, ComC::class, ComD::class, ComE::class, ComF::class, ComG::class, ComH::class), registry.componentRegistry.keys)

            for ((kClass, component) in registry.componentRegistry) {
                when (kClass) {
                    ComA::class -> {
                        assertEquals(setOf<KClass<out Component>>(ComB::class, ComC::class), component.dependants)
                        assertTrue(component.isUserAdded)
                    }
                    ComB::class -> {
                        assertEquals(setOf<KClass<out Component>>(ComE::class), component.dependants)
                        assertFalse(component.isUserAdded)
                    }
                    ComC::class -> {
                        assertEquals(setOf<KClass<out Component>>(ComF::class), component.dependants)
                        assertFalse(component.isUserAdded)
                    }
                    ComD::class -> {
                        assertEquals(setOf<KClass<out Component>>(ComF::class), component.dependants)
                        assertFalse(component.isUserAdded)
                    }
                    ComE::class -> {
                        assertEquals(setOf<KClass<out Component>>(ComG::class), component.dependants)
                        assertFalse(component.isUserAdded)
                    }
                    ComF::class -> {
                        assertEquals(setOf<KClass<out Component>>(ComG::class, ComH::class), component.dependants)
                        assertFalse(component.isUserAdded)
                    }
                    ComG::class -> {
                        assertEquals(setOf(), component.dependants)
                        assertTrue(component.isUserAdded)
                    }
                    ComH::class -> {
                        assertEquals(setOf(), component.dependants)
                        assertTrue(component.isUserAdded)
                    }
                }
            }
        }

        //Test1
        generateDependencyTree()

        //Simulate Removal of C
        var registryBeforeRemoval = registry.componentRegistry

        assertTrue(registry.removeComponent(registry.getComponent(ComC::class)!!))

        //Check that only ComA is still present
        assertEquals(setOf(ComA::class), registry.componentRegistry.keys)

        //Check that all Components have no dependants
        for ((_, component) in registryBeforeRemoval) {
            assertEquals(setOf(), component.dependants)
        }



        //Test2
        generateDependencyTree()

        //Simulate Removal of E
        registryBeforeRemoval = registry.componentRegistry

        assertTrue(registry.removeComponent(registry.getComponent(ComE::class)!!))

        //Check that only B, E and G are missing
        assertEquals(setOf(ComA::class, ComC::class, ComD::class, ComF::class, ComH::class), registry.componentRegistry.keys)

        //Check that all Components correct dependants
        for ((kClass, component) in registryBeforeRemoval) {
            when (kClass) {
                ComA::class -> assertEquals(setOf<KClass<out Component>>(ComC::class), component.dependants)
                ComB::class -> assertEquals(setOf(), component.dependants)
                ComC::class -> assertEquals(setOf<KClass<out Component>>(ComF::class), component.dependants)
                ComD::class -> assertEquals(setOf<KClass<out Component>>(ComF::class), component.dependants)
                ComE::class -> assertEquals(setOf(), component.dependants)
                ComF::class -> assertEquals(setOf<KClass<out Component>>(ComH::class), component.dependants)
                ComG::class -> assertEquals(setOf(), component.dependants)
                ComH::class -> assertEquals(setOf(), component.dependants)
            }
        }


        //Test3
        generateDependencyTree()

        //Simulate removal of A
        registryBeforeRemoval = registry.componentRegistry

        assertTrue(registry.removeComponent(registry.getComponent(ComA::class)!!))

        //Check that nothing is present anymore
        assertEquals(setOf(), registry.componentRegistry.keys)

        //Check that all Components have no dependants
        for ((_, component) in registryBeforeRemoval) {
            assertEquals(0, component.dependants.size)
        }
    }

    @Test
    fun testComponentFunctionExecution() {
        val dummyComponent = object : DummyComponent(setOf(), false) {
            override fun onAdd() {
                throw RuntimeException("Simulate Execution of onAdd")
            }

            override fun onRemove() {
                throw RuntimeException("Simulate Execution of onRemove")
            }

            override fun execute(vararg params: String) {
                throw RuntimeException("Simulate Execution of execute with Parameters ${params.contentToString()}")
            }
        }

        var exception: RuntimeException = assertThrows {
            registry.addComponent(dummyComponent)
        }

        assertEquals("Simulate Execution of onAdd", exception.message)

        exception = assertThrows {
            registry.executeComponentIfPresent(dummyComponent::class, "additional", "parameters")
        }

        assertEquals("Simulate Execution of execute with Parameters ${arrayOf("additional", "parameters").contentToString()}", exception.message)

        exception = assertThrows {
            registry.removeComponent(dummyComponent)
        }

        assertEquals("Simulate Execution of onRemove", exception.message)

        assertDoesNotThrow { registry.executeComponentIfPresent(dummyComponent::class) }
    }
}