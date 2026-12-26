package com.daymark.app

import com.daymark.app.model.Category
import com.daymark.app.model.Circle
import com.daymark.app.model.CircleCategory
import com.daymark.app.model.Person
import com.daymark.app.ui.screens.groups.GroupsViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupsViewModelTest {
    @Test
    fun membersOnlyIncludesPublicPeopleInTheSelectedCircle() {
        val circle = Circle("family", "Family", CircleCategory.FAMILY)
        val people = listOf(
            person(id = "1", circle = "family"),
            person(id = "2", circle = "Family", isPrivate = true),
            person(id = "3", circle = "Office")
        )

        val members = GroupsViewModel().members(circle, people)

        assertEquals(listOf("1"), members.map(Person::id))
    }

    private fun person(id: String, circle: String, isPrivate: Boolean = false) = Person(
        id = id,
        name = "Person $id",
        category = Category.FAMILY,
        eventTitle = "Birthday",
        eventMonth = 1,
        eventDay = 1,
        isPrivate = isPrivate,
        circle = circle
    )
}
