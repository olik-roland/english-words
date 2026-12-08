## Run

```
mvn spring-boot:run
```

Then open http://localhost:8080. Run the tests with `mvn test`.

## Pages

| URL | What it does |
|---|---|
| `/` | Home page with the five games and your best score in each |
| `/learn` | All the words with part of speech, meaning and an example sentence |
| `/learn/add` | Form to add your own word (word, part of speech, meaning, example) as a new card |
| `/learn/flashcards` | One word at a time; the meaning opens with an HTML `<details>` element |
| `/games/quiz` | 1. Meaning Quiz: choose the right meaning from four options |
| `/games/scramble` | 2. Word Scramble: unscramble the letters, with the meaning as a hint |
| `/games/matching` | 3. Match Up: match all ten words to their meanings with drop-downs |
| `/games/hangman` | 4. Hangman: guess the word letter by letter, six lives |
| `/games/fillblank` | 5. Fill in the Blank: type the missing word in an example sentence |

## How it works

- `service/WordService` holds the words: 10 built-in ones plus any added at `/learn/add` (kept in memory until restart).
- Each player's game state lives in a `@SessionScope` bean (`QuizGame`, `ScrambleGame`, `FillBlankGame`, `HangmanGame`),
  so every browser has its own game. `service/Progress` keeps the best score per game.
- `game/RoundBasedGame` is the shared base for the three one-question-per-word games
  and is served by `web/RoundGameController` at `/games/{key}`.
- Every answer is a form POST, followed by a redirect back to the game page (Post/Redirect/Get),
  so reloading the page never submits an answer twice.
