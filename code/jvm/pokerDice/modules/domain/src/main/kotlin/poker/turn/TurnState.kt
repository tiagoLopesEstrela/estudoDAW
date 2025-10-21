package poker.turn

import poker.Face

data class TurnState(
    val playerId: Int,
    var currentDice: List<Face>,
    var rollsLeft: Int
)