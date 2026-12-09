## Run

```
mvn spring-boot:run
```

Then open http://localhost:8080. Run the tests with `mvn test`.

## Pages

| URL | What it does |
|---|---|
| `/` | Home page: the five games in order, which are done (with the score), which one is next and which are still locked |
| `/learn` | All the words with part of speech, English and Hungarian meaning and an example sentence; delete one word, clear all words, or restore the starter words |
| `/learn/add` | Type an English word and the AI (Google Gemini) fills in part of speech, English and Hungarian meaning and an example sentence. "Fill in myself" shows every field |
| `/learn/flashcards` | One word at a time; the meaning opens with an HTML `<details>` element |
| `/practice` | Choose exactly 10 words from the database (or 10 random ones). Then the five games are played in order with only those words |
| `/practice/results` | After all five games: the score of each game, the total out of 50 and your 10 words. Play again or choose new words |
| `/games/quiz` | 1. Meaning Quiz: choose the right meaning from four options |
| `/games/scramble` | 2. Word Scramble: unscramble the letters, with the Hungarian meaning as a hint |
| `/games/matching` | 3. Match Up: match the ten chosen words to their Hungarian meanings with drop-downs |
| `/games/hangman` | 4. Hangman: guess the word letter by letter, six lives |
| `/games/fillblank` | 5. Fill in the Blank: type the missing word in an example sentence |

## How it works

- `model/Word` is a plain class (id, term, part of speech, meaning, Hungarian meaning, example) with getters and setters.
- `service/DefaultWords` holds the 10 starter words. They are put into the database the first time the app starts, and again by "Restore starter words".
- `service/WordService` manages the word list (add, delete, clear, restore) and `service/WordRepository` saves it in PostgreSQL, so your words are still there after a restart.
- `src/main/resources/db/migration` (Flyway) creates the `words` table; `db/migration/V2__Starter_words` adds the starter words once.
- `service/PracticeSession` (session scoped) keeps the 10 chosen words and how far the learner is on the path.
  A game only opens when every game before it is finished; trying to skip ahead redirects to the current game.
  All games take their words from here, not from the whole word list.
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

## Database (PostgreSQL)

The words are saved in PostgreSQL, in the `english_words` schema of the built-in `postgres` database.
You don't have to create anything: Flyway makes the schema, the `words` table and the 10 starter words
the first time the app starts.

1. Make sure PostgreSQL is running on `localhost:5432`.
2. Put the password of the `postgres` user in `application-local.properties` (git-ignored):

   ```properties
   spring.datasource.password=your-password
   ```

To use another server, user or port, set `spring.datasource.url` / `spring.datasource.username`
there too (or the `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables).
You can see the words in pgAdmin under *postgres → Schemas → english_words → Tables → words*.

The tests don't need PostgreSQL: they use a fresh in-memory H2 database (`src/test/resources/config/application.properties`).
