package com.example.zamerpro.ui

import com.example.zamerpro.model.Room
import com.example.zamerpro.model.RoomGeometry
import com.example.zamerpro.testutil.FakeHouseRepository
import com.example.zamerpro.testutil.MainDispatcherRule
import com.example.zamerpro.ui.room.RoomAction
import com.example.zamerpro.ui.room.RoomEvent
import com.example.zamerpro.ui.room.RoomViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RoomViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeHouseRepository()

    private fun filledViewModel(width: String = "3,5") = RoomViewModel("h1", null, repository).apply {
        onAction(RoomAction.RoomNameChanged("  Спальня "))
        onAction(RoomAction.RoomWightChanged(width))
        onAction(RoomAction.RoomLengthChanged("4"))
        onAction(RoomAction.RoomHeightChanged("2.7"))
    }

    @Test
    fun `saves room, accepting a decimal comma and trimming the name`() = runTest {
        val viewModel = filledViewModel()

        viewModel.onAction(RoomAction.SaveClicked)

        val room = repository.savedRooms.single()
        assertEquals("Спальня", room.name)
        assertEquals(RoomGeometry.Rectangular(width = 3.5, length = 4.0, height = 2.7), room.sizeArea)
        assertEquals(RoomEvent.NavigateBackToHouse, viewModel.events.first())
    }

    @Test
    fun `invalid width shows an error and saves nothing`() = runTest {
        val viewModel = filledViewModel(width = "-1")

        viewModel.onAction(RoomAction.SaveClicked)

        assertTrue(repository.savedRooms.isEmpty())
        assertTrue(viewModel.events.first() is RoomEvent.ShowError)
    }

    @Test
    fun `second tap does not create a duplicate`() = runTest {
        val viewModel = filledViewModel()

        viewModel.onAction(RoomAction.SaveClicked)
        viewModel.onAction(RoomAction.SaveClicked)

        assertEquals(1, repository.savedRooms.size)
    }

    @Test
    fun `failed save unlocks the button`() = runTest {
        repository.saveError = IllegalStateException("диск заполнен")
        val viewModel = filledViewModel()

        viewModel.onAction(RoomAction.SaveClicked)

        assertFalse(viewModel.uiStateRoom.value.isLoading)
        assertTrue(viewModel.events.first() is RoomEvent.ShowError)
    }

    @Test
    fun `editing keeps custom footage`() = runTest {
        repository.storedRoom = Room(
            id = 7,
            houseId = "h1",
            name = "Коридор",
            sizeArea = RoomGeometry.CustomWalls(listOf(5.0)),
            listWindow = emptyList(),
            listDoor = emptyList(),
            listCustomArea = emptyList(),
            listCustomFootage = listOf(2.5),
        )
        val viewModel = RoomViewModel("h1", 7, repository)

        viewModel.onAction(RoomAction.SaveClicked)

        val room = repository.savedRooms.single()
        assertEquals(7, room.id)
        assertEquals(listOf(2.5), room.listCustomFootage)
    }
}
