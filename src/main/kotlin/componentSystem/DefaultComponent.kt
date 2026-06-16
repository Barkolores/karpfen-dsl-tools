package componentSystem

import kotlin.reflect.KClass

/**
 *  Default Component Implementation
 */

abstract class DefaultComponent(
    override val isUserAdded: Boolean,
    vararg params: String
) : Component {
    override val dependencies: Set<KClass<out Component>> = emptySet()
    override val dependants: MutableSet<KClass<out Component>> = mutableSetOf()
    override var markedForDeletion: Boolean = false
    override fun onAdd() {}
    override fun onRemove() {}
    override fun execute(vararg params: String) {
        TODO("Not yet implemented")
    }
}