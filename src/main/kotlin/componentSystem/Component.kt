package componentSystem

import kotlin.reflect.KClass

/**
 *  Interface for Components
 */

interface Component {

    //Components required by this component
    val dependencies: Set<KClass<out Component>>

    //Components that require this component
    val dependants: MutableSet<KClass<out Component>>

    val isUserAdded: Boolean

    var markedForDeletion: Boolean

    fun addDependant(componentClass: KClass<out Component>) {
        dependants.add(componentClass)
    }

    fun removeDependant(componentClass: KClass<out Component>) {
        dependants.remove(componentClass)
    }

    fun requestDeletion(): Boolean {
        if (markedForDeletion) {
            return false
        }
        markedForDeletion = true
        return true
    }

    fun unlockDeletion() {
        markedForDeletion = false
    }

    fun safeToCleanUp(): Boolean {
        return dependants.isEmpty() && !isUserAdded
    }

    fun onAdd()

    fun onRemove()

    //Logic of the component should be implemented here
    //Additional parameters can be used to alter execution behavior
    fun execute(vararg params: String)
}