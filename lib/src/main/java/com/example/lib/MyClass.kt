package com.example.lib

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking

class MyClass {



}

val nameFlow : Flow<String> = flow{
    delay(1000L)
    for(i in 1..11)emit("$i i am it")
}

val ageFlow: Flow<Int> = flow{
    delay(1000L)
    for(i in 1..10)emit(i)
}

val newFlow = combine(nameFlow,ageFlow){ name , age ->
    "$name and $age"
}
val fastFlow = flow{
    for (i in 1..5)emit(i)
}


fun main() = runBlocking {
    fastFlow.conflate().collect {
        println(it)
    }
}