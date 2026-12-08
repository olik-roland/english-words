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
| `/learn/add` | Type an English word and the AI (Google Gemini) fills in part of speech, English and Hungarian meaning and an example sentence. "Fill in myself" shows every field |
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

## AI word lookup (Google Gemini, free)

1. Get a free API key at https://aistudio.google.com/apikey
2. Give it to the app in **one** of these ways:
   - environment variable `GEMINI_API_KEY` (in IntelliJ: Run configuration → Environment variables), or
   - a file `application-local.properties` in the project folder containing `ai.gemini.api-key=YOUR_KEY`
     (this file is in `.gitignore`, so the key is never committed).
3. Optional: change the model with `GEMINI_MODEL` or `ai.gemini.model` (default `gemini-flash-latest`).

Without a key the add page simply shows the manual form. The code is in `service/WordAiService`.
