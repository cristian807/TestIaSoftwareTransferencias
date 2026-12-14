-- Datos de ejemplo del enunciado (solo desarrollo). Los acumulados quedan en el dia y mes actuales de Colombia.
INSERT INTO accounts (account_number, type, holder_document, status, available_balance, gmf_exempt,
                      exempt_accumulated_month, exempt_month, daily_accumulated, daily_date)
SELECT v.account_number, v.type, v.holder_document, v.status, v.available_balance, v.gmf_exempt,
       v.exempt_accumulated_month,
       TO_CHAR(NOW() AT TIME ZONE 'America/Bogota', 'YYYY-MM'),
       v.daily_accumulated,
       (NOW() AT TIME ZONE 'America/Bogota')::date
FROM (VALUES
    ('0011-2203-4471', 'PERSONAL',    'CC 1020334118',   'ACTIVA',    7450000::bigint,    FALSE, 0::bigint,        1200000::bigint),
    ('0011-2203-5582', 'PERSONAL',    'CC 52881904',     'ACTIVA',    1000000::bigint,    FALSE, 0::bigint,        0::bigint),
    ('0011-2203-6693', 'PERSONAL',    'CC 79455210',     'ACTIVA',    25300000::bigint,   TRUE,  18000000::bigint, 0::bigint),
    ('0011-2203-7704', 'PERSONAL',    'CC 1144092775',   'BLOQUEADA', 3200000::bigint,    FALSE, 0::bigint,        0::bigint),
    ('0011-2203-8815', 'PERSONAL',    'CC 43771506',     'ACTIVA',    9800000::bigint,    TRUE,  2500000::bigint,  4200000::bigint),
    ('0090-1100-0012', 'EMPRESARIAL', 'NIT 900456781-3', 'ACTIVA',    1820000000::bigint, FALSE, 0::bigint,        187400000::bigint),
    ('0090-1100-0023', 'EMPRESARIAL', 'NIT 901223904-7', 'ACTIVA',    64000000::bigint,   FALSE, 0::bigint,        0::bigint),
    ('0011-2203-9926', 'PERSONAL',    'CC 1037651330',   'ACTIVA',    520000::bigint,     FALSE, 0::bigint,        0::bigint)
) AS v(account_number, type, holder_document, status, available_balance, gmf_exempt,
       exempt_accumulated_month, daily_accumulated)
ON CONFLICT (account_number) DO NOTHING;
