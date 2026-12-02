DELETE FROM player_items
WHERE item_id IN ('frame.iron', 'frame.bronze', 'frame.silver', 'frame.gold', 'frame.platinum', 'frame.diamond',
                  'crown.iron', 'crown.bronze', 'crown.silver', 'crown.gold', 'crown.platinum', 'crown.diamond');

UPDATE profiles SET frame_id = NULL
WHERE frame_id IN ('frame.iron', 'frame.bronze', 'frame.silver', 'frame.gold', 'frame.platinum', 'frame.diamond');

UPDATE profiles SET crown_id = NULL
WHERE crown_id IN ('crown.iron', 'crown.bronze', 'crown.silver', 'crown.gold', 'crown.platinum', 'crown.diamond');
