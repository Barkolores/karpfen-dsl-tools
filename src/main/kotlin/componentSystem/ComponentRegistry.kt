package componentSystem

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.reflect.KClass

/**
 * Component Registry for managing the components of a [ComponentSystem]
 */

class ComponentRegistry {

    private val _componentRegistry: ConcurrentHashMap<KClass<out Component>, Component> = ConcurrentHashMap()

    val componentRegistry get() = _componentRegistry.toMap()

    //Atomic Boolean for preventing multiple threads to change dependency tree simultaneously
    private val isUpdatingComponents: AtomicBoolean = AtomicBoolean(false)

    //Requests an update to the dependency tree
    fun requestComponentUpdate(): Boolean {
        return isUpdatingComponents.compareAndSet(false, true)
    }

    fun unlockComponentUpdate() {
        isUpdatingComponents.lazySet(false)
    }

    fun addComponent(component: Component): Boolean {
        if (_componentRegistry.containsKey(component::class)) {
            return false
        }
        for (kClass in component.dependencies.toList()) {
            if (_componentRegistry.containsKey(kClass)) {
                //Update existing dependencies
                _componentRegistry[kClass]!!.addDependant(component::class)
            } else {
                //Or create new dependency
                val dependency = ComponentFactory.createComponent(kClass, false)
                dependency.addDependant(component::class)
                addComponent(dependency)
            }
        }
        _componentRegistry[component::class] = component
        component.onAdd()
        return true
    }

    fun removeComponent(component: Component): Boolean {
        if (!_componentRegistry.containsKey(component::class) || !component.requestDeletion()) {
            return false
        }
        //Remove Dependants
        for (kClass in component.dependants.toList()) {
            _componentRegistry[kClass]?.let {
                removeComponent(it)
            }
        }
        _componentRegistry.remove(component::class)
        component.onRemove()
        //Remove dependant entry in dependencies, optionally clean dependency if they do not have any dependants and are not added by the user
        for (kClass in component.dependencies.toList()) {
            _componentRegistry[kClass]?.let {
                it.removeDependant(component::class)
                if (it.safeToCleanUp()) removeComponent(it)
            }
        }
        component.unlockDeletion()
        return true
    }

    fun getComponent(kClass: KClass<out Component>): Component? {
        return _componentRegistry[kClass]
    }

    fun executeComponentIfPresent(componentClass: KClass<out Component>, vararg params: String) {
        _componentRegistry[componentClass]?.execute(*params)
    }
}