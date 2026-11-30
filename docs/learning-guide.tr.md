# Projeyi açıklayarak öğrenme

Bu projenin amacı yalnızca çalışan kod değil; Java, yazılım mühendisliği ve pazarlama kararlarını gerekçeleriyle açıklayabilmek. README ve API sözleşmesi İngilizce; bu çalışma rehberi kavramları Türkçe pekiştirir.

## 1. Bir isteği kod içinde izle

Önce POST /api/v1/customers isteğini controller, request DTO, service, repository ve migration üzerinden takip et. Entity veritabanı modelidir; DTO dış sözleşmedir. Constructor injection bağımlılıkları görünür kılar. Transaction bir iş adımının veritabanında birlikte tamamlanmasını sağlar.

Aynı e-posta için iki eşzamanlı istek servis kontrolünü geçebilir. Bu yüzden benzersizliği veritabanı da korur; saveAndFlush kısıt hatasını işlem içinde görünür kılar. Siparişteki version alanı ise eski bir kayıt kopyasının daha yeni durum geçişini ezmesini engeller.

## 2. Demo sonucunu elle hesapla

2026-06-30 ve PLN için Demo VIP müşterisinin beş tamamlanmış siparişi vardır: F=5, M=5×200=1000.00 PLN, son satın alımı bir gün önce olduğundan R=1. Onaylanan kurallarla R puanı 5, F puanı 4, M puanı 4 ve segment VIP olur.

EUR siparişini PLN toplamına ekleme. PLACED sipariş tamamlanmış satın alım değildir; REFUNDED sipariş de bu politika kapsamında dışarıda kalır. BigDecimal para basamaklarını korur; para birimi ise tutarın anlamını belirler.

Siparişsiz müşteride R=null, F=0, M=0.00 olur. R=0 aynı gün uygun satın alımı ifade eder. INACTIVE etiketi tek başına müşteri kaybını kanıtlamaz; NEW de ilk yaşam boyu sipariş demek değildir.

## 3. SQL ve test kapsamını ayırt et

LEFT JOIN koşulundaki durum/tarih/para birimi filtreleri siparişsiz müşterileri görünür tutar. Segment filtresi sayfalamadan önce uygulanır; aksi halde ekrandaki sayfa eksik veya yanlış sayılır. Özet ve CSV tüm seçili grubu kapsar, tek sayfayı değil.

Mockito testleri HTTP sözleşmesi ve servis davranışını hızlı kontrol eder. Gerçek PostgreSQL testleri SQL, migration, indeks, foreign key ve sayfalama davranışını doğrular. Bir mock testi PostgreSQL uyumluluğu kanıtı değildir. Demo yükleyicisinin dolu tabloda durması da veri koruma davranışının parçasıdır.

## 4. Analizden pazarlama hipotezine geç

Segmentasyon grupları tanımlar; targeting hangi gruba hangi amaçla yaklaşılacağını seçer; positioning önerinin müşteriye hangi değeri sunacağını açıklar. VIP erken erişimi ile At Risk geri kazanım deneyi farklı hipotezlerdir. API bu hipotezleri önerir; iletişim izni veya gerçek kampanya başarısı üretmez.

Bir deney öncesinde uygun hedef kitleyi, takip süresini, KPI pay/paydasını ve kontrol grubunu belirle. Gösterilen sentetik toplamlar gerçek gelir veya dönüşüm artışı iddiası değildir. Kampanya öneri metni ile ölçülmüş sonuç arasındaki farkı açıklayabilmelisin.

## 5. AI entegrasyonu için temel

Bu API deterministik bir başlangıç çözümüdür. İleride bir modelin taslaklarını değerlendirmek için bu çözümü karşılaştırma noktası olarak kullanabiliriz. Modelin RFM, uygunluk veya parasal hesapları belirlemesine izin vermeyiz. Kişisel veri, maliyet, gecikme, çıktı doğrulama ve hata durumunda geri dönüş önceden tasarlanır. Şu anda ücretli AI çağrısı yoktur.

## Görüşme soruları

1. DTO doğrulaması, veritabanı kısıtı ve optimistic locking hangi farklı sorunları çözüyor?
2. Filtreyi sayfalamadan sonra uygulasaydık liste, özet ve CSV neden birbiriyle çelişebilirdi?
3. Bir At Risk grubuna öneri üretmek ile reactivation rate ölçmek arasında hangi ek veri ve deney tasarımı gerekiyor?

Önerilen çalışma: demo çıktısını elle hesapla, ilgili testi bul, küçük bir sentetik sipariş değişikliğinin sonucunu önce tahmin et; ardından API sonucuyla karşılaştır. Önemli uygulamaları açıklayabildiğinde öğrenme değerlendirmesini birlikte tamamlayabiliriz.
