package domain.poker

data class Round(val players: List<Player>) {
    val turns = players.size
}