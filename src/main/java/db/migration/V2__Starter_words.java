package db.migration;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.DefaultWords;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.PreparedStatement;

/**
 * Puts the starter words from {@link DefaultWords} into the new table. Flyway runs this only once,
 * so if the learner later deletes the starter words they stay deleted after a restart.
 */
public class V2__Starter_words extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        String sql = "INSERT INTO words (term, part_of_speech, meaning, hungarian, example) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement insert = context.getConnection().prepareStatement(sql)) {
            for (Word w : DefaultWords.create()) {
                insert.setString(1, w.getTerm());
                insert.setString(2, w.getPartOfSpeech());
                insert.setString(3, w.getMeaning());
                insert.setString(4, w.getHungarian());
                insert.setString(5, w.getExample());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }
}
