private fun checkWin() {

    if (boxes.size == goals.size &&
        boxes.containsAll(goals)
    ) {

        if (levelNumber == 100) {

            Toast.makeText(
                this,
                "مبروك! لقد أكملت جميع مستويات اللعبة. المستوى 100 هو الأخير!",
                Toast.LENGTH_LONG
            ).show()

        } else {

            Toast.makeText(
                this,
                "أحسنت! أكملت المستوى $levelNumber. اضغط التالي للمتابعة.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
