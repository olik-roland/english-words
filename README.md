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
| `/learn/flashcards` | One word at a time; reveal the meaning with the button or the space bar, change cards with ← → |
| `/practice` | Choose exactly 10 words from the database (or 10 random ones). Then the five games are played in order with only those words |
| `/practice/results` | After all five games: the score of each game, the total out of 50 and your 10 words. Play again or choose new words |
| `/games/quiz` | 1. Meaning Quiz: choose the right meaning from four options |
| `/games/scramble` | 2. Word Scramble: unscramble the letters, with the Hungarian meaning as a hint |
| `/games/matching` | 3. Match Up: match the ten chosen words to their Hungarian meanings with drop-downs |
| `/games/hangman` | 4. Hangman: guess the word letter by letter (click or type on the keyboard), six lives |
| `/games/fillblank` | 5. Fill in the Blank: type the missing word in an example sentence |

## How it works

**Backend (Spring Boot, `src/main/java`)**

- `model/Word` is a JPA entity (id, term, part of speech, meaning, Hungarian meaning, example).
- `service/DefaultWords` holds the 10 starter words. They are put into the database the first time the app starts, and again by "Restore starter words".
- `service/WordService` manages the word list (add, delete, clear, restore) and `service/WordRepository` saves it in PostgreSQL.
- `src/main/resources/db/migration` (Flyway) creates the `words` table; `db/migration/V2__Starter_words` adds the starter words once.
- `service/PracticeSession` keeps the 10 chosen words and how far the learner is on the path.
  A game only opens when every game before it is finished. All games take their words from here.
- The game logic and scores stay on the server in `@SessionScope` beans (`QuizGame`, `ScrambleGame`, `FillBlankGame`,
  `HangmanGame`, `PracticeSession`, `Progress`), like JSF managed beans, so every browser has its own game.
- `web/api/` is the REST API the Vue app uses:

  | Endpoint | What it does |
  |---|---|
  | `GET /api/words`, `GET /api/words/options` | The word list; parts of speech and whether the AI is set up |
  | `POST /api/words`, `POST /api/words/ai` | Add a word by hand or with the AI (201 = added, 422 = something to fix) |
  | `DELETE /api/words/{id}`, `DELETE /api/words`, `POST /api/words/restore` | Delete one, clear all, restore the starter words |
  | `GET /api/practice`, `POST /api/practice`, `POST /api/practice/random`, `POST /api/practice/again` | The practice path; choose 10 words; random words; play all five again |
  | `GET /api/games/{key}`, `POST /api/games/{key}/answer`, `POST /api/games/{key}/restart` | Quiz, Scramble, Fill in the Blank |
  | `GET /api/games/hangman`, `POST …/guess`, `POST …/next`, `POST …/restart` | Hangman |
  | `GET /api/games/matching`, `POST /api/games/matching` | Match Up: the words and meanings; check the answers |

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
