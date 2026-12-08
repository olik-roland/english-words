## Run

```
mvn spring-boot:run
```

Then open http://localhost:8080. Run the tests with `mvn test`.

## Pages

| URL | What it does |
|---|---|
| `/` | Home page with the five games and your best score in each |
| `/learn` | All the words with part of speech, English and Hungarian meaning and an example sentence; delete one word, clear all words, or restore the starter words |
| `/learn/add` | Form to add your own word (word, part of speech, English meaning, Hungarian meaning, example) as a new card |
| `/learn/flashcards` | One word at a time; the meaning opens with an HTML `<details>` element |
| `/games/quiz` | 1. Meaning Quiz: choose the right meaning from four options |
| `/games/scramble` | 2. Word Scramble: unscramble the letters, with the meaning as a hint |
| `/games/matching` | 3. Match Up: match all ten words to their meanings with drop-downs |
| `/games/hangman` | 4. Hangman: guess the word letter by letter, six lives |
| `/games/fillblank` | 5. Fill in the Blank: type the missing word in an example sentence |

## How it works

- `model/Word` is a plain class (id, term, part of speech, meaning, Hungarian meaning, example) with getters and setters.
- `service/DefaultWords` holds the 10 starter words; edit that list to change them.
- `service/WordService` holds the current word list: add, delete, clear and restore. Changes are kept in memory until restart.
- Each player's game state lives in a `@SessionScope` bean (`QuizGame`, `ScrambleGame`, `FillBlankGame`, `HangmanGame`),
  so every browser has its own game. `service/Progress` keeps the best score per game.
- `game/RoundBasedGame` is the shared base for the three one-question-per-word games
  and is served by `web/RoundGameController` at `/games/{key}`.
- Every answer is a form POST, followed by a redirect back to the game page (Post/Redirect/Get),
  so reloading the page never submits an answer twice.
