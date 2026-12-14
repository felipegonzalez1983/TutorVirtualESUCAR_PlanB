package cl.duoc.tutorvirtual.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.rules.TestWatcher
import org.junit.runner.Description

// Reemplaza Dispatchers.Main (que en una prueba unitaria no existe)
// por un dispatcher de pruebas. Así viewModelScope funciona en la JVM.
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

// Algunos ViewModels cambian a Dispatchers.IO dentro de viewModelScope.
// Esta función espera (con un límite de tiempo) a que la condición se cumpla.
suspend fun esperarHasta(
    limiteMillis: Long = 5_000,
    condicion: () -> Boolean
) {
    withContext(Dispatchers.Default) {
        withTimeout(limiteMillis) {
            while (!condicion()) {
                delay(10)
            }
        }
    }
}
