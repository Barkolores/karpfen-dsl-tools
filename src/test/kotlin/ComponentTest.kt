import componentSystem.Component
import componentSystem.DefaultComponent
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue


class ComponentTest {

    @Test
    fun testDependantAdditionAndRemoval() {

        val dummyComponent = object : DefaultComponent(false) {}

        val dependants = mutableSetOf<KClass<out Component>>(
            object : DefaultComponent(true) {}::class,
            object : DefaultComponent(false) {}::class,
            object : DefaultComponent(true) {}::class,
        )

        for (dependant in dependants) {
            dummyComponent.addDependant(dependant)
        }

        assertEquals(dependants, dummyComponent.dependants)

        for (dependant in dependants) {
            dummyComponent.removeDependant(dependant)
        }

        assertEquals(0, dummyComponent.dependants.size)
    }

    @Test
    fun testSafeToCleanUp() {
        val componentAddedByUser = object : DefaultComponent(isUserAdded = true) {}
        val componentWithDependant = object : DefaultComponent(isUserAdded = false) {}.also { it.addDependant(DefaultComponent::class) }
        val safeToCleanComponent = object : DefaultComponent(isUserAdded = false) {}

        assertFalse(componentAddedByUser.safeToCleanUp())
        assertFalse(componentWithDependant.safeToCleanUp())
        assertTrue(safeToCleanComponent.safeToCleanUp())
    }

    @Test
    fun testDeletionRequest() {
        val componentToBeDeleted = object : DefaultComponent(isUserAdded = false) {}

        assertTrue(componentToBeDeleted.requestDeletion())
        assertFalse(componentToBeDeleted.requestDeletion())
    }

}