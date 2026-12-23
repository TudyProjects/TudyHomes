# TudyHomes

Boyuta göre otomatik ikonlu 54 slotluk GUI, silme onay menüsü ve yetki bazlı ev limitleri sunan asenkron SQLite ev yönetim eklentisi.

## Öne Çıkan Özellikler

- 54 slotluk sayfalı Evler GUI menüsü ve boyuta göre otomatik ikon (Dünya / Nether / End)
- Sol tıkla ışınlanma (bekleme süresi + hareketle iptal), sağ tıkla 27 slotluk silme onay menüsü
- Yetki bazlı ev limitleri (`tudyhomes.limit.<sayı>`) ve bekleme süresi atlama yetkisi
- Esnek `messages.yml` (CHAT / ACTIONBAR / TITLE) ve asenkron SQLite veri tabanı

## Komutlar

| Komut | Türkçe Alias | Açıklama |
| :--- | :--- | :--- |
| `/homes` | `/evler` | Evler GUI menüsünü açar |
| `/home [ev]` | `/ev [ev]` | Belirtilen eve ışınlanır veya evler menüsünü açar |
| `/sethome <ev>` | `/evayarla <ev>` | Bulunduğun konuma yeni ev kaydeder |
| `/delhome <ev>` | `/evsil <ev>` | Belirtilen evi siler |
| `/tudyhomes reload` | `—` | Yapılandırma ve mesaj dosyalarını yeniler |

## Yetkiler (Permissions)

| Yetki | Varsayılan | Açıklama |
| :--- | :---: | :--- |
| `tudyhomes.admin` | `op` | Eklenti yapılandırmasını yenileme yetkisi |
| `tudyhomes.limit.<sayı>` | `—` | Oyuncunun kaydedebileceği maksimum ev hakkı |
| `tudyhomes.limit.unlimited` | `op` | Sınırsız ev hakkı verir |
| `tudyhomes.bypass.warmup` | `op` | Işınlanma bekleme süresini atlar |

## Kurulum

### Gereksinimler
- Paper 26.4.1+ & Java 25

### Adımlar
1. En güncel `TudyHomes-1.0.jar` dosyasını [Releases](https://github.com/TudyProjects/TudyHomes/releases/latest) sayfasından indirin.
2. İndirdiğiniz `.jar` dosyasını sunucunuzun `plugins/` klasörüne atın.
3. Sunucuyu başlatın; `plugins/TudyHomes/` altında yapılandırma ve veri dosyaları otomatik oluşturulur.
4. `config.yml` üzerinden ayarları ve isteğe bağlı `auto-update: true` otomatik güncelleme seçeneğini düzenleyin.

---
**Geliştirici:** `tudy314` · **Seri:** [TudyProjects](https://github.com/TudyProjects)
