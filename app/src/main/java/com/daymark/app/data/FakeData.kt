package com.daymark.app.data

import com.daymark.app.model.Category
import com.daymark.app.model.Circle
import com.daymark.app.model.CircleCategory
import com.daymark.app.model.Person
import com.daymark.app.model.ShareCircle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

object FakeData {
    val circles = listOf(
        ShareCircle("family", "Family Circle"),
        ShareCircle("friends", "Close Friends"),
        ShareCircle("work", "Work Buddies")
    )

    val circleNames = listOf("Family", "Close Friends", "Work")

    private val initialCircles = listOf(
        Circle("family", "Family", CircleCategory.FAMILY, "The people who feel like home."),
        Circle("friends", "Friends", CircleCategory.FRIENDS, "Good times and familiar faces."),
        Circle("office", "Office", CircleCategory.OFFICE, "The people you work alongside.")
    )
    private val _circles = MutableStateFlow(initialCircles)
    val circlesFlow = _circles.asStateFlow()

    private val initialPeople = listOf(
        Person(
            id = "1",
            name = "Sarah Jenkins",
            category = Category.FAMILY,
            eventTitle = "Birthday",
            eventMonth = 5,
            eventDay = 15,
            phoneNumber = "+1 555-0192",
            isPrivate = false
        ),
        Person(
            id = "2",
            name = "David Miller",
            category = Category.FRIENDS,
            eventTitle = "Work Anniversary",
            eventMonth = 6,
            eventDay = 1,
            phoneNumber = "+1 555-0143",
            isPrivate = true
        ),
        Person(
            id = "3",
            name = "Alex Rivera",
            category = Category.OFFICE,
            eventTitle = "Birthday",
            eventMonth = 7,
            eventDay = 20,
            phoneNumber = null,
            isPrivate = false,
            circle = "Office"
        ),
        Person(
            id = "4",
            name = "Mom",
            category = Category.FAMILY,
            eventTitle = "Mother's Day",
            eventMonth = 5,
            eventDay = 11,
            phoneNumber = "+1 555-0188",
            isPrivate = false
        )
    )

    private val _people = MutableStateFlow(initialPeople)
    val people = _people.asStateFlow()
    val samplePeople: List<Person>
        get() = people.value

    fun findPerson(id: String): Person? = people.value.firstOrNull { it.id == id }

    fun findPersonByName(name: String): Person? {
        val normalizedName = name.trim().normalizeName()
        return people.value.firstOrNull { it.name.normalizeName() == normalizedName }
    }

    fun savePerson(person: Person): Person {
        val normalizedName = person.name.trim().normalizeName()
        val existingByName = people.value.firstOrNull {
            it.id != person.id && it.name.normalizeName() == normalizedName
        }
        val savedPerson = person.copy(
            id = existingByName?.id ?: person.id,
            name = person.name.trim(),
            circle = if (person.isPrivate) "Personal" else person.circle
        )
        val current = people.value
        val existingIndex = current.indexOfFirst {
            it.id == savedPerson.id || it.id == person.id
        }
        val updatedPeople = current.filterNot {
            it.id == savedPerson.id || it.id == person.id
        }.toMutableList()
        if (existingIndex >= 0) {
            updatedPeople.add(existingIndex.coerceAtMost(updatedPeople.size), savedPerson)
        } else {
            updatedPeople.add(savedPerson)
        }
        _people.value = updatedPeople
        return savedPerson
    }

    fun createCircle(name: String, category: CircleCategory, description: String): Circle? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank() || _circles.value.any { it.name.equals(trimmedName, true) }) {
            return null
        }
        val circle = Circle(UUID.randomUUID().toString(), trimmedName, category, description.trim())
        _circles.value = _circles.value + circle
        return circle
    }

    fun updateCircle(circle: Circle): Boolean {
        val trimmedName = circle.name.trim()
        if (trimmedName.isBlank() || _circles.value.none { it.id == circle.id }) return false
        if (_circles.value.any { it.id != circle.id && it.name.equals(trimmedName, true) }) {
            return false
        }
        val oldName = _circles.value.first { it.id == circle.id }.name
        val updated = circle.copy(name = trimmedName, description = circle.description.trim())
        _circles.value = _circles.value.map { if (it.id == circle.id) updated else it }
        if (oldName != updated.name) {
            _people.value = _people.value.map {
                if (!it.isPrivate && it.circle.equals(oldName, ignoreCase = true)) {
                    it.copy(circle = updated.name)
                } else {
                    it
                }
            }
        }
        return true
    }

    fun deleteCircle(id: String): Boolean {
        val circle = _circles.value.firstOrNull { it.id == id } ?: return false
        _circles.value = _circles.value.filterNot { it.id == id }
        _people.value = _people.value.map {
            if (!it.isPrivate && it.circle.equals(circle.name, ignoreCase = true)) {
                it.copy(circle = "No circle")
            } else {
                it
            }
        }
        return true
    }

    private fun String.normalizeName(): String = trim().lowercase()
}
