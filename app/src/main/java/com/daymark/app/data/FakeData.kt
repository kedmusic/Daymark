package com.daymark.app.data

import com.daymark.app.model.Category
import com.daymark.app.model.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object FakeData {
    val circles = listOf("Family", "Close Friends", "Work")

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
            isPrivate = false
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

    private fun String.normalizeName(): String = trim().lowercase()
}
