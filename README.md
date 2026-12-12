# ZenZone — Kişisel Ajanda

ZenZone, kişisel etkinliklerin, kategorilerin, etiketlerin ve hatırlatmaların yönetildiği web tabanlı bir ajanda uygulamasıdır. PostgreSQL, Java, Spring Boot, Thymeleaf ve Spring Security kullanılarak geliştirilmiştir.

> Bu proje BMT-311 Veritabanı Sistemleri dönem projesi için hazırlanmıştır.

## İçindekiler

- [Özellikler](#özellikler)
- [Kullanılan Teknolojiler](#kullanılan-teknolojiler)
- [Gereksinim Eşleşmesi](#gereksinim-eşleşmesi)
- [Kurulum](#kurulum)
- [Çalıştırma](#çalıştırma)
- [Demo Hesapları](#demo-hesapları)
- [Veritabanı Tasarımı](#veritabanı-tasarımı)
- [Saklı Prosedürler ve Trigger'lar](#saklı-prosedürler-ve-triggerlar)
- [Proje Yapısı](#proje-yapısı)
- [Ekip Çalışma Düzeni](#ekip-çalışma-düzeni)
- [Sorun Giderme](#sorun-giderme)

## Özellikler

### Kullanıcı tarafı

- Kullanıcı girişi ve kayıt
- Kişisel gösterge paneli
- Bugünün etkinlikleri ve yaklaşan 7 gün
- Etkinlik ekleme, listeleme, güncelleme, silme
- Tarih aralığı, kategori, etiket, durum ve metin ile filtreleme
- Etkinlik durumu değiştirme: planlandı, tamamlandı, iptal edildi
- Kategori ekleme, listeleme, güncelleme, silme
- Etiket ekleme, listeleme, güncelleme, silme
- Etkinliklere birden fazla etiket bağlama ve etikete göre filtreleme
- Etkinlik bazlı hatırlatma ekleme, güncelleme, silme
- Tarih aralığına göre kategori ve günlük yoğunluk raporu
- Profil ve şifre güncelleme

### Yönetici tarafı

- Tüm kullanıcıları listeleme, ekleme, güncelleme, silme
- Kullanıcı rolü ve aktiflik durumu yönetimi
- Audit log (denetim kaydı) görüntüleme ve filtreleme
- Kullanıcı bazında sistem raporu
- Kendi hesabını silme/pasife alma koruması
- Son aktif yöneticinin silinmesini/pasife alınmasını engelleme

### Veritabanı tarafı

- 3. normal formda şema
- Saklı prosedürler (`CREATE PROCEDURE` / `CALL`)
- Rapor fonksiyonları (`RETURNS TABLE`)
- Trigger'lar:
  - otomatik `updated_at`
  - audit log kaydı
  - çakışan etkinlik engeli
  - hatırlatma zamanı doğrulaması
  - etiket sahipliği doğrulaması
- Foreign key, unique, check ve index kısıtları
- Etkinlik-etiket arasında çoka-çok ilişki (`event_tag` birleşim tablosu)
- BCrypt ile şifre saklama

## Kullanılan Teknolojiler

| Katman | Teknoloji |
|---|---|
| Dil | Java 21 |
| Uygulama çatısı | Spring Boot 4.2 |
| Web | Spring MVC + Thymeleaf |
| Güvenlik | Spring Security, BCrypt |
| Veri erişimi | Spring JDBC (`JdbcTemplate`, `CallableStatement`) |
| Veritabanı | PostgreSQL 18 |
| Build | Maven Wrapper |
| Arayüz | HTML, CSS, az miktarda vanilla JavaScript |
| Diyagramlar | PlantUML (ER + UML) |

## Gereksinim Eşleşmesi

| Ders gereksinimi | Projedeki karşılığı |
|---|---|
| PostgreSQL veya Oracle | PostgreSQL 18 |
| Java veya C# | Java 21 + Spring Boot |
| En az 3 nesne için CRUD | Kullanıcı, kategori, etiket, etkinlik, hatırlatma |
| Web veya masaüstü | Web uygulaması |
| Stored procedure | `db/02_procedures.sql` içinde 8 prosedür |
| Trigger | `db/03_triggers.sql` içinde 13 trigger |
| Normalizasyon | 3NF şema + `docs/veritabani-tasarimi.md` |
| Kullanıcı giriş paneli | `/login` |
| En az 2 kullanıcı tipi | `ADMIN`, `USER` |
| Sorgulara arayüzden erişim | Dashboard, etkinlik filtreleri, raporlar, audit ekranı |
| En fazla 2 kişilik grup | Linux/Windows uyumlu kurulum ve Git akışı |

## Kurulum

Projede Docker veya Flyway kullanılmaz. Her geliştirici kendi bilgisayarında PostgreSQL çalıştırır ve şema `db/` altındaki SQL dosyalarıyla kurulur.

### 1. PostgreSQL'i kurun

- **Linux:** dağıtımınızın paket yöneticisiyle PostgreSQL 18 ve `psql` kurun.
- **Windows:** PostgreSQL'in resmi kurulum paketini kullanın. Kurulum sırasında `postgres` kullanıcısı için belirlediğiniz şifreyi not edin.

Kurulumdan sonra `psql` komutunun çalıştığını kontrol edin:

```bash
psql --version
```

Windows'ta `psql` PATH'te yoksa tam yolu kullanın:

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" --version
```

### 2. Veritabanı ve kullanıcı oluşturun

Linux'ta `postgres` kullanıcısıyla:

```bash
sudo -u postgres psql -c "CREATE ROLE zenzone LOGIN PASSWORD 'zenzone';"
sudo -u postgres psql -c "CREATE DATABASE zenzone OWNER zenzone;"
```

Windows'ta pgAdmin veya `psql` ile `postgres` kullanıcısı olarak:

```sql
CREATE ROLE zenzone LOGIN PASSWORD 'zenzone';
CREATE DATABASE zenzone OWNER zenzone;
```

Rol zaten varsa `CREATE ROLE` satırını atlayabilirsiniz.

### 3. Şemayı kurun

Proje kök dizininde:

**Linux / macOS**

```bash
PGPASSWORD=zenzone psql -h localhost -U zenzone -d zenzone \
  -v ON_ERROR_STOP=1 -f db/install.sql
```

**Windows PowerShell**

```powershell
$env:PGPASSWORD = "zenzone"
$env:PGCLIENTENCODING = "UTF8"
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h localhost -U zenzone `
  -d zenzone -v ON_ERROR_STOP=1 -f db/install.sql
```

Bu komut `public` şemasını silip yeniden oluşturur; yani mevcut yerel verileri temizler. Geliştirme sırasında şemayı sıfırlamak için aynı komutu tekrar çalıştırabilirsiniz.

**pgAdmin ile kurulum**

`db/install.sql` psql'e özgü `\ir` ve `\encoding` komutlarını kullanır. pgAdmin kullanıyorsanız bunun yerine tek parça dosyayı kullanın:

1. `zenzone` veritabanına bağlanın.
2. **Query Tool**'u açın.
3. `db/zenzone_full.sql` dosyasını açın.
4. **Execute script** ile tüm dosyayı çalıştırın.

`db/zenzone_full.sql`, `00_reset.sql` ile `04_seed.sql` arasındaki tüm adımları tek bir SQL betiğinde birleştirir; pgAdmin'in anlayamayacağı psql meta-komutları içermez.

### 4. Bağlantı ayarları

Varsayılan ayarlar `src/main/resources/application.yml` içindedir:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/zenzone?escapeSyntaxCallMode=call
    username: zenzone
    password: zenzone
```

Farklı bir veritabanı kullanıyorsanız ortam değişkenleriyle geçersiz kılabilirsiniz:

**Linux**

```bash
export DB_URL="jdbc:postgresql://localhost:5432/zenzone?escapeSyntaxCallMode=call"
export DB_USER="zenzone"
export DB_PASSWORD="zenzone"
```

**Windows PowerShell**

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/zenzone?escapeSyntaxCallMode=call"
$env:DB_USER = "zenzone"
$env:DB_PASSWORD = "zenzone"
```

## Çalıştırma

**Linux**

```bash
./mvnw spring-boot:run
```

**Windows PowerShell**

```powershell
.\mvnw.cmd spring-boot:run
```

Uygulama: <http://localhost:8080>

Birim testleri çalıştırmak için:

```bash
./mvnw test
```

Windows:

```powershell
.\mvnw.cmd test
```

İlk açılışta giriş ekranı gelir:

- <http://localhost:8080/login>
- <http://localhost:8080/register>

### Java sürümü

Proje Java 21 ile derlenir. Ortamınızda birden fazla JDK varsa:

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw spring-boot:run
```

Windows'ta `JAVA_HOME` sistem değişkenini JDK 21 dizinine ayarlayın.

## Demo Hesapları

| Rol | Kullanıcı adı | Şifre |
|---|---|---|
| ADMIN | `admin` | `admin123` |
| USER | `demo` | `demo123` |
| USER | `ayse` | `ayse123` |

Demo verileri bugünün tarihine göre oluşturulur; böylece dashboard her zaman dolu görünür.

## Veritabanı Tasarımı

Ayrıntılı ER diyagramı ve normalizasyon açıklaması: [`docs/veritabani-tasarimi.md`](docs/veritabani-tasarimi.md)

- ER diyagramı: [`docs/diagrams/ZenZone-ER.svg`](docs/diagrams/ZenZone-ER.svg)
- UML sınıf diyagramı: [`docs/diagrams/ZenZone-UML.svg`](docs/diagrams/ZenZone-UML.svg)
- PlantUML kaynakları: `docs/diagrams/*.puml`

Temel tablolar:

| Tablo | Amaç |
|---|---|
| `role` | Kullanıcı rolleri |
| `app_user` | Kullanıcı hesapları |
| `category` | Kullanıcıya ait kategoriler |
| `tag` | Kullanıcıya ait etiketler |
| `agenda_event` | Etkinlikler |
| `event_tag` | Etkinlik-etiket çoka-çok ilişkisi |
| `reminder` | Etkinlik hatırlatmaları |
| `audit_log` | Trigger'ların ürettiği değişiklik kayıtları |

Şema 3NF olacak şekilde ayrıştırılmıştır. Tekrarlanan roller, kategoriler, etiketler ve hatırlatmalar ayrı tablolarda tutulur; etkinlik-etiket çoka-çok ilişkisi `event_tag` birleşim tablosuyla çözülür.

## Saklı Prosedürler ve Trigger'lar

### Prosedürler

| Prosedür | Görev |
|---|---|
| `sp_create_event` | Kategori sahipliğini doğrulayıp etkinlik ekler |
| `sp_update_event` | Etkinliği günceller, hatırlatma zamanlarını doğrular |
| `sp_delete_event` | Kullanıcıya ait etkinliği siler |
| `sp_set_event_status` | Etkinlik durumunu değiştirir |
| `sp_set_event_tags` | Etkinliğin etiketlerini topluca günceller |
| `sp_create_reminder` | Hatırlatma ekler |
| `sp_update_reminder` | Hatırlatmayı günceller |
| `sp_delete_reminder` | Hatırlatmayı siler |

### Rapor fonksiyonları

| Fonksiyon | Görev |
|---|---|
| `fn_get_agenda` | Tarih aralığındaki etkinlikleri kategori bilgisiyle döndürür |
| `fn_category_summary` | Kategori bazında etkinlik, tamamlanan ve süre özeti |
| `fn_daily_event_counts` | Günlük etkinlik sayıları |
| `fn_admin_user_summary` | Kullanıcı bazında etkinlik/kategori özeti |

### Trigger'lar

| Trigger | Görev |
|---|---|
| `trg_*_updated_at` | `updated_at` alanını otomatik günceller |
| `trg_*_audit` | Ekleme/güncelleme/silme işlemlerini `audit_log` tablosuna yazar |
| `trg_event_no_overlap` | Aynı kullanıcı için çakışan etkinlikleri reddeder |
| `trg_reminder_valid_time` | Hatırlatmanın etkinlik başlangıcından sonra olmasını engeller |
| `trg_event_tag_owner` | Etiketin, etkinliğin sahibi olan kullanıcıya ait olmasını sağlar |

Audit trigger'ı `app_user` kayıtlarında `password_hash` alanını JSON'a yazmadan temizler.

## Proje Yapısı

```text
zenzone/
  db/
    00_reset.sql          # public şemasını temizler
    01_schema.sql         # tablolar, kısıtlar, indexler
    02_procedures.sql     # prosedürler ve rapor fonksiyonları
    03_triggers.sql       # trigger fonksiyonları ve trigger'lar
    04_seed.sql           # demo verileri
    install.sql           # psql ile hepsini sırayla çalıştırır
    zenzone_full.sql      # pgAdmin uyumlu tek parça kurulum betiği
  docs/
    veritabani-tasarimi.md
    gereksinim-eslesmesi.md
    demo-senaryosu.md
    diagrams/
      zenzone-er.puml
      ZenZone-ER.svg
      ZenZone-ER.png
      zenzone-uml.puml
      ZenZone-UML.svg
      ZenZone-UML.png
  src/main/java/com/zenzone/
    config/               # Spring Security
    controller/           # MVC controller'ları
    dto/                  # form ve filtre nesneleri
    exception/            # iş kuralı hataları
    model/                # kayıt nesneleri
    repository/           # JDBC ve prosedür çağrıları
    security/             # UserDetailsService, CurrentUserService
    service/              # iş kuralları
    util/                 # tarih ve hata yardımcıları
  src/main/resources/
    templates/            # Thymeleaf sayfaları
    static/css/app.css    # arayüz stili
    application.yml
  mvnw / mvnw.cmd         # Maven wrapper (Linux / Windows)
```

## Ekip Çalışma Düzeni

Şema Git'teki SQL dosyalarıyla paylaşılır. Her geliştirici kendi yerel PostgreSQL veritabanını kullanır.

Bir değişiklik yapıldığında:

1. İlgili SQL dosyasını güncelleyin.
2. Değişikliği commit edip push edin.
3. Diğer geliştirici `git pull` yaptıktan sonra `db/install.sql` dosyasını tekrar çalıştırır.
4. İki taraf da aynı şemaya sahip olur.

`db/install.sql` veritabanını sıfırladığı için yerel veriler silinir. Proje demo verileriyle çalıştığı için bu kabul edilebilir. Veri korunması gerekiyorsa önce `pg_dump` ile yedek alınmalıdır.

Windows/Linux satır sonu farklarını önlemek için `.gitattributes` dosyası SQL, Java, HTML ve CSS dosyalarını LF olarak tutar.

`db/zenzone_full.sql` dosyası `00_reset.sql` ile `04_seed.sql` arasındaki dosyaların birleşimidir. Şema değiştiğinde bu dosyayı da güncelleyin; pgAdmin ile kurulum yapan kişiler bunu kullanır.

## Sorun Giderme

### `Connection refused`

PostgreSQL servisinin çalıştığını kontrol edin:

```bash
pg_isready -h localhost -p 5432
```

### `password authentication failed`

`application.yml` veya `DB_PASSWORD` değerinin yerel PostgreSQL şifresiyle aynı olduğundan emin olun.

### Türkçe karakterler bozuk

Windows PowerShell'de:

```powershell
$env:PGCLIENTENCODING = "UTF8"
```

Ardından `db/install.sql` dosyasını tekrar çalıştırın.

### Şema değişiklikleri görünmüyor

`db/install.sql` dosyasını tekrar çalıştırın. Bu işlem yerel veritabanını sıfırlar.

### Uygulama 8080 portunu kullanamıyor

```bash
SERVER_PORT=8081 ./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
$env:SERVER_PORT = "8081"
.\mvnw.cmd spring-boot:run
```

## Ek Belgeler

- [Veritabanı tasarımı ve normalizasyon](docs/veritabani-tasarimi.md)
- [Gereksinim eşleşmesi](docs/gereksinim-eslesmesi.md)
- [Demo senaryosu](docs/demo-senaryosu.md)
