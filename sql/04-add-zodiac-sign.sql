-- =====================================================
-- AI宠物星座字段
-- =====================================================
-- 迁移版本: 04
-- 创建时间: 2026-04-06
-- 描述: 为t_ai_pet表新增zodiac_sign字段，存储AI宠物的西方星座
-- =====================================================

-- 添加zodiac_sign字段
ALTER TABLE t_ai_pet ADD COLUMN IF NOT EXISTS zodiac_sign VARCHAR(32);

-- 添加CHECK约束（限定为12个有效星座值）
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_zodiac_sign'
    ) THEN
        ALTER TABLE t_ai_pet ADD CONSTRAINT chk_zodiac_sign CHECK (
            zodiac_sign IS NULL OR zodiac_sign IN (
                'ARIES', 'TAURUS', 'GEMINI', 'CANCER',
                'LEO', 'VIRGO', 'LIBRA', 'SCORPIO',
                'SAGITTARIUS', 'CAPRICORN', 'AQUARIUS', 'PISCES'
            )
        );
    END IF;
END $$;

-- 添加注释
COMMENT ON COLUMN t_ai_pet.zodiac_sign IS '西方星座（根据出生日期自动计算）';

-- 回填已有数据：根据birth_datetime计算星座
UPDATE t_ai_pet SET zodiac_sign = CASE
    WHEN EXTRACT(MONTH FROM birth_datetime) = 3 AND EXTRACT(DAY FROM birth_datetime) >= 21 THEN 'ARIES'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 4 AND EXTRACT(DAY FROM birth_datetime) <= 19 THEN 'ARIES'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 4 AND EXTRACT(DAY FROM birth_datetime) >= 20 THEN 'TAURUS'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 5 AND EXTRACT(DAY FROM birth_datetime) <= 20 THEN 'TAURUS'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 5 AND EXTRACT(DAY FROM birth_datetime) >= 21 THEN 'GEMINI'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 6 AND EXTRACT(DAY FROM birth_datetime) <= 21 THEN 'GEMINI'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 6 AND EXTRACT(DAY FROM birth_datetime) >= 22 THEN 'CANCER'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 7 AND EXTRACT(DAY FROM birth_datetime) <= 22 THEN 'CANCER'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 7 AND EXTRACT(DAY FROM birth_datetime) >= 23 THEN 'LEO'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 8 AND EXTRACT(DAY FROM birth_datetime) <= 22 THEN 'LEO'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 8 AND EXTRACT(DAY FROM birth_datetime) >= 23 THEN 'VIRGO'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 9 AND EXTRACT(DAY FROM birth_datetime) <= 22 THEN 'VIRGO'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 9 AND EXTRACT(DAY FROM birth_datetime) >= 23 THEN 'LIBRA'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 10 AND EXTRACT(DAY FROM birth_datetime) <= 23 THEN 'LIBRA'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 10 AND EXTRACT(DAY FROM birth_datetime) >= 24 THEN 'SCORPIO'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 11 AND EXTRACT(DAY FROM birth_datetime) <= 22 THEN 'SCORPIO'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 11 AND EXTRACT(DAY FROM birth_datetime) >= 23 THEN 'SAGITTARIUS'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 12 AND EXTRACT(DAY FROM birth_datetime) <= 21 THEN 'SAGITTARIUS'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 12 AND EXTRACT(DAY FROM birth_datetime) >= 22 THEN 'CAPRICORN'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 1 AND EXTRACT(DAY FROM birth_datetime) <= 19 THEN 'CAPRICORN'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 1 AND EXTRACT(DAY FROM birth_datetime) >= 20 THEN 'AQUARIUS'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 2 AND EXTRACT(DAY FROM birth_datetime) <= 18 THEN 'AQUARIUS'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 2 AND EXTRACT(DAY FROM birth_datetime) >= 19 THEN 'PISCES'
    WHEN EXTRACT(MONTH FROM birth_datetime) = 3 AND EXTRACT(DAY FROM birth_datetime) <= 20 THEN 'PISCES'
    ELSE NULL
END
WHERE zodiac_sign IS NULL;
