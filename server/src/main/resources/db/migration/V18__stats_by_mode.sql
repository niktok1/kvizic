ALTER TABLE profiles ADD COLUMN solo_answers_given INT NOT NULL DEFAULT 0;
ALTER TABLE profiles ADD COLUMN solo_answers_correct INT NOT NULL DEFAULT 0;
ALTER TABLE profiles ADD COLUMN podiums INT NOT NULL DEFAULT 0;
ALTER TABLE profiles ADD COLUMN best_room_score INT NULL;

UPDATE profiles
SET solo_answers_given = (
        SELECT COALESCE(SUM(mp.answered), 0)
        FROM match_players mp
        JOIN matches m ON m.id = mp.match_id
        WHERE mp.player_id = profiles.player_id
          AND m.kind = 'SOLO'
    ),
    solo_answers_correct = (
        SELECT COALESCE(SUM(mp.correct), 0)
        FROM match_players mp
        JOIN matches m ON m.id = mp.match_id
        WHERE mp.player_id = profiles.player_id
          AND m.kind = 'SOLO'
    ),
    podiums = (
        SELECT COUNT(*)
        FROM match_players mp
        JOIN matches m ON m.id = mp.match_id
        WHERE mp.player_id = profiles.player_id
          AND m.kind <> 'SOLO'
          AND mp.finished
          AND mp.standing <= 3
          AND m.participants >= 4
    ),
    best_room_score = (
        SELECT MAX(mp.score)
        FROM match_players mp
        JOIN matches m ON m.id = mp.match_id
        WHERE mp.player_id = profiles.player_id
          AND m.kind <> 'SOLO'
          AND mp.finished
    );
