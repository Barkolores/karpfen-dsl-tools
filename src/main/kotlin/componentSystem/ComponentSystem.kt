package componentSystem

/**
 * Interface for classes utilizing the component system
 */

interface ComponentSystem {

    val componentRegistry: ComponentRegistry

    fun addComponent(component: Component): Boolean {
        return componentRegistry.addComponent(component)
    }

    fun removeComponent(component: Component): Boolean {
        return componentRegistry.removeComponent(component)
    }
}