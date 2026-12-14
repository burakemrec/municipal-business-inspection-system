-- Fotoğraftaki Gaziantep lokanta denetim maddeleri, bütün gıda işletmelerinde
-- kullanılabilmeleri için global kriter olarak tanımlanır.
UPDATE inspection_criterion
SET active = FALSE,
    updated_at = CURRENT_TIMESTAMP
WHERE lower(name) IN (
    lower('Genel hijyen'),
    lower('Gıda saklama koşulları'),
    lower('Fiyat listesi görünürlüğü'),
    lower('Üretim alanı temizliği'),
    lower('Gramaj uygunluğu'),
    lower('Raf son kullanma tarihleri'),
    lower('Etiket ve fiyat uyumu')
);

INSERT INTO inspection_criterion
    (name, description, category_id, weight, active, display_order, created_at, updated_at)
SELECT criterion.name,
       criterion.description,
       NULL,
       1.00,
       TRUE,
       criterion.display_order,
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM (VALUES
    ('İşyeri açma ve çalıştırma ruhsatı var mı?',
     'İşletmenin geçerli işyeri açma ve çalışma ruhsatı kontrol edilir.', 10),
    ('Yangın tüpü var mı?',
     'Uygun, erişilebilir ve kullanım süresi geçmemiş yangın tüpü kontrol edilir.', 20),
    ('Hijyen belgesi var mı?',
     'Gerekli personelin hijyen belgeleri kontrol edilir.', 30),
    ('Ecza dolabı var mı?',
     'İlk yardım için erişilebilir ecza dolabı kontrol edilir.', 40),
    ('İşyerinin detaylı genel temizliği ve tertip düzeni uygun mu?',
     'İşletmenin bütün alanlarında temizlik, tertip ve düzen kontrol edilir.', 50),
    ('Periyodik ilaçlama yapılıyor mu?',
     'Periyodik haşere mücadelesi ve buna ilişkin kayıtlar kontrol edilir.', 60),
    ('Fiyat tarifesi var mı?',
     'Güncel fiyat tarifesinin tüketicinin görebileceği yerde bulunması kontrol edilir.', 70),
    ('Personelin maske, eldiven, bone, temiz kıyafet ve kişisel bakımı uygun mu?',
     'Personelin işe uygun koruyucu ekipmanı, kıyafeti ve kişisel hijyeni kontrol edilir.', 80),
    ('Sigara içilmez levhası var mı?',
     'Mevzuata uygun sigara içilmez uyarısının görünür olması kontrol edilir.', 90),
    ('Kapaklı çöp kovası var mı?',
     'Atıkların kapaklı ve temiz çöp kovalarında tutulması kontrol edilir.', 100),
    ('Ürünlerin son kullanma tarihi satışa uygun mu?',
     'Satıştaki ürünlerin son tüketim ve tavsiye edilen tüketim tarihleri kontrol edilir.', 110),
    ('Fiyat tarifesi ile kasa fiyatları uyumlu mu?',
     'İlan edilen fiyatlarla kasada uygulanan fiyatların aynı olması kontrol edilir.', 120),
    ('Masalarda fiyat tarifesi var mı?',
     'Masa servisi yapılan işletmelerde fiyat tarifesinin müşteriye sunulması kontrol edilir.', 130),
    ('Bay ve bayan lavabo var mı?',
     'İşletme kapasitesine ve mevzuata uygun lavabo imkânı kontrol edilir.', 140),
    ('Hazırlama, pişirme ve bulaşık yıkama bölümleri ayrı şekilde mi?',
     'Çapraz bulaşmayı önleyecek ayrı çalışma bölümleri kontrol edilir.', 150),
    ('Baca filtre sistemi var mı? (Fırını olanlar için)',
     'Fırın bulunan işletmelerde uygun baca ve filtre sistemi kontrol edilir.', 160),
    ('Genel havalandırma yapılıyor mu?',
     'İşletmenin yeterli ve çalışır havalandırma sistemi kontrol edilir.', 170),
    ('Tuvaletlerde kağıt havlu ve sabun var mı?',
     'Tuvaletlerde hijyen için kağıt havlu ve sabun bulunması kontrol edilir.', 180),
    ('Gıdalar uygun koşullarda muhafaza ediliyor mu?',
     'Gıdaların bulaşmayı ve bozulmayı önleyecek koşullarda saklanması kontrol edilir.', 190),
    ('Soğuk zincir gerektiren ürünler uygun şekilde muhafaza ediliyor mu?',
     'Soğuk zincir ürünlerinin uygun sıcaklıkta saklanması kontrol edilir.', 200)
) AS criterion(name, description, display_order)
WHERE NOT EXISTS (
    SELECT 1
    FROM inspection_criterion existing
    WHERE existing.category_id IS NULL
      AND lower(existing.name) = lower(criterion.name)
);
