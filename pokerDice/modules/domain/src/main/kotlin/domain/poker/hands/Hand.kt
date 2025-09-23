package domain.poker.hands

import domain.poker.Face

class Hand(val faces: List<Face>) {
    init {
        require(faces.size==5) {  }
    }

}

fun isFiveOfAKind(hand: Hand): Boolean {
    val value = hand.faces.first()
    return hand.faces.all { it == value }
}

fun isFourOfAKind(hand: Hand): Boolean {
    val counts = hand.faces.groupingBy { it }.eachCount()
    return counts.containsValue(4)
}

fun isFullHouse(hand: Hand): Boolean {
    val counts = hand.faces.groupingBy { it }.eachCount().values.sorted()
    return counts == listOf(2, 3)
}

fun isStraight(hand: Hand): Boolean {
    val sorted = hand.faces.map { it.ordinal }.sorted()
    return sorted.zipWithNext().all { (a, b) -> b - a == 1 }
}

fun isThreeOfAKind(hand: Hand): Boolean {
    val counts = hand.faces.groupingBy { it }.eachCount()
    return counts.containsValue(3) && counts.size == 3
}

fun isTwoPair(hand: Hand): Boolean {
    val counts = hand.faces.groupingBy { it }.eachCount().values
    return counts.count { it == 2 } == 2
}

fun isOnePair(hand: Hand): Boolean {
    val counts = hand.faces.groupingBy { it }.eachCount().values
    return counts.count { it == 2 } == 1 && counts.count { it == 1 } == 3
}

fun isBust(hand: Hand): Boolean {
    return !isFiveOfAKind(hand) &&
            !isFourOfAKind(hand) &&
            !isFullHouse(hand) &&
            !isStraight(hand) &&
            !isThreeOfAKind(hand) &&
            !isTwoPair(hand) &&
            !isOnePair(hand)
}