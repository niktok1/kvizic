UPDATE topics SET name_sr = 'Остали спортови', name_en = 'Other sports' WHERE id = 'SPORT';
UPDATE topic_names SET "name" = 'Ostali sportovi' WHERE topic_id = 'SPORT' AND lang IN ('hr', 'bs');
UPDATE topic_names SET "name" = 'Drugi športi' WHERE topic_id = 'SPORT' AND lang = 'sl';
UPDATE topic_names SET "name" = 'Други спортови' WHERE topic_id = 'SPORT' AND lang = 'mk';

DELETE FROM question_topics WHERE topic_id = 'SPORT'
    AND question_id IN (SELECT question_id FROM question_topics WHERE topic_id IN ('FOOTBALL', 'BASKETBALL'));
