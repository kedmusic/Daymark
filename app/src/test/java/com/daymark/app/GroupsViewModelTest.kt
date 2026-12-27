package com.daymark.app

import com.daymark.app.model.Category
import com.daymark.app.model.Person
import com.daymark.app.model.ShareCircle
import com.daymark.app.ui.screens.groups.GroupsViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupsViewModelTest {
    @Test
    fun membersOnlyIncludesPublicPeopleInTheSelectedCircle() {
        val familyCircle = ShareCircle("family", "Family Circle")
        val circles = listOf(familyCircle)
        val people = listOf(
            person(id = "1", category = Category.FAMILY),
            person(id = "2", category = Category.FAMILY, isPrivate = true),
            person(id = "3", category = Category.OFFICE)
        )

        val viewModel = GroupsViewModel(initialPeople = people, initialCircles = circles)
        val members = viewModel.members(familyCircle.id)

        assertEquals(listOf("1"), members.map(Person::id))
    }

    private fun person(id: String, category: Category, isPrivate: Boolean = false) = Person(
        id = id,
        name = "Person $id",
        category = category,
        eventTitle = "Birthday",
        eventMonth = 1,
        eventDay = 1,
        isPrivate = isPrivate
    )
}
