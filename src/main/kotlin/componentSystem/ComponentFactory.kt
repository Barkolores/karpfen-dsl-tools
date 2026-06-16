package componentSystem

import kotlin.reflect.KClass
import kotlin.reflect.full.primaryConstructor

/**
 * Factory for producing Components
 * Adds a registry for easier construction
 */

object ComponentFactory {

    private val _classRegistry = mutableMapOf<String, KClass<out Component>>()

    val classRegistry get() = _classRegistry.toMap()

    fun registerClass(name: String, componentClass: KClass<out Component>): Boolean {
        if (!_classRegistry.containsKey(name)) {
            _classRegistry[name] = componentClass
            return true
        }
        return false
    }

    fun deregisterClass(name: String): Boolean {
        return _classRegistry.remove(name) != null
    }

    fun resetClassRegistry() {
        _classRegistry.clear()
    }

    //Create a component by registry entry
    //Additional Parameters can be specified to alter constructor behavior
    fun createComponent(componentName: String, isUserAdded: Boolean, vararg params: String): Component {
        val componentClass = classRegistry[componentName]

        check(componentClass !== null) {"$componentName has no corresponding component class"}
        check(!componentClass.isAbstract) {"$componentName is linked to an abstract class or interface ${componentClass.simpleName}"}
        check(componentClass.primaryConstructor !== null) {"$componentName has no primary constructor"}

        return buildComponent(componentClass, isUserAdded, *params)
    }

    //Create a component by class
    //Additional Parameters can be specified to alter constructor behavior
    fun createComponent(componentClass: KClass<out Component>, isUserAdded: Boolean, vararg params: String): Component {

        check(!componentClass.isAbstract) {"${componentClass.simpleName} is abstract"}
        check(componentClass.primaryConstructor !== null) {"${componentClass.simpleName} has no primary constructor"}

        return buildComponent(componentClass, isUserAdded, *params)
    }

    private fun buildComponent(componentClass: KClass<out Component>, isUserAdded: Boolean, vararg params: String): Component {
        val constructor = componentClass.primaryConstructor!!

        val args = buildMap {
            put(constructor.parameters[0], isUserAdded)

            val constructorParams = constructor.parameters.getOrNull(1)
            if (constructorParams != null) {
                put(constructorParams, params)
            }
        }
        return constructor.callBy(args)
    }
}