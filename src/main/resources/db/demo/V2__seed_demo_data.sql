-- Fictional demo data, only loaded with the `demo` profile. Dates are relative to the day
-- the app starts, so the "upcoming deadlines" endpoint always has something to show.
-- (CURRENT_DATE + n works in both H2 and PostgreSQL.)

INSERT INTO funding_programme (name, donor, url, max_amount, currency, application_deadline, status) VALUES
    ('Community Digital Skills Fund', 'Example Foundation',     'https://example.org/digital-skills', 80000.00,  'EUR', CURRENT_DATE + 12,  'OPEN'),
    ('Green Neighbourhoods Call',     'Example Climate Trust',  'https://example.org/green',          250000.00, 'EUR', CURRENT_DATE + 45,  'OPEN'),
    ('Youth Culture Micro-Grants',    'Example Arts Council',   'https://example.org/youth-culture',  15000.00,  'USD', CURRENT_DATE + 5,   'OPEN'),
    ('Resilient Cities Pilot',        'Example Development Bank', 'https://example.org/resilient',    500000.00, 'USD', CURRENT_DATE - 20,  'CLOSED');

INSERT INTO grant_application (programme_id, title, requested_amount, owner_name, status, internal_deadline, submitted_at, notes) VALUES
    ((SELECT id FROM funding_programme WHERE name = 'Community Digital Skills Fund'),
        'Digital skills for seniors', 45000.00, 'Alex Morgan', 'DRAFT', CURRENT_DATE + 7, NULL, 'First draft of the budget is still missing.'),
    ((SELECT id FROM funding_programme WHERE name = 'Community Digital Skills Fund'),
        'Library coding club', 20000.00, 'Sam Rivera', 'IN_REVIEW', CURRENT_DATE + 3, NULL, 'Waiting for the finance check.'),
    ((SELECT id FROM funding_programme WHERE name = 'Green Neighbourhoods Call'),
        'Pocket parks in three districts', 180000.00, 'Alex Morgan', 'DRAFT', CURRENT_DATE + 30, NULL, NULL),
    ((SELECT id FROM funding_programme WHERE name = 'Youth Culture Micro-Grants'),
        'Open-air theatre weekend', 12000.00, 'Jordan Lee', 'IN_REVIEW', CURRENT_DATE + 2, NULL, NULL),
    ((SELECT id FROM funding_programme WHERE name = 'Resilient Cities Pilot'),
        'Flood early-warning sensors', 350000.00, 'Sam Rivera', 'SUBMITTED', CURRENT_DATE - 25, CURRENT_TIMESTAMP - INTERVAL '26' DAY, 'Submitted before the call closed.'),
    ((SELECT id FROM funding_programme WHERE name = 'Resilient Cities Pilot'),
        'Heat-island mapping', 90000.00, 'Jordan Lee', 'APPROVED', CURRENT_DATE - 40, CURRENT_TIMESTAMP - INTERVAL '41' DAY, NULL),
    ((SELECT id FROM funding_programme WHERE name = 'Youth Culture Micro-Grants'),
        'Street art festival', 9000.00, 'Alex Morgan', 'REJECTED', CURRENT_DATE - 60, CURRENT_TIMESTAMP - INTERVAL '61' DAY, 'Outside the funding priorities.'),
    ((SELECT id FROM funding_programme WHERE name = 'Green Neighbourhoods Call'),
        'Community composting network', 60000.00, 'Jordan Lee', 'WITHDRAWN', NULL, NULL, 'Partner organisation dropped out.');
