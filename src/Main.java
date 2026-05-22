import crawler.HtmlPriceExtractor;
import domain.Product;
import service.CrawlerService;
import service.ProductService;

public class Main {
    public static void main(String[] args) {
        ProductService productService = new ProductService();

        if (args.length > 0) {
            registerProductFromArgs(productService, args);
        } else {
            registerDefaultProductsIfEmpty(productService);
        }

        CrawlerService crawlerService = new CrawlerService(productService, new HtmlPriceExtractor());
        crawlerService.execute();
        productService.listAll();
    }

    private static void registerProductFromArgs(ProductService productService, String[] args) {
        if (args.length == 0) return;
        if (args.length < 6 || args.length % 2 != 0) {
            throw new IllegalArgumentException(
                    "Usage: <sku> <productName> <storeName1> <url1> <storeName2> <url2> ...");
        }

        Product product = new Product(args[0], args[1], null);
        for (int i = 2; i < args.length; i += 2) {
            product.addLink(args[i], args[i + 1]);
        }

        productService.create(product);
    }

    private static void registerDefaultProductsIfEmpty(ProductService productService) {
        if (!productService.listProducts().isEmpty()) return;

        createProduct(productService, "PS5-SLIM-DIGITAL", "PlayStation 5 Slim Digital",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/875818/"},
                        {"Mercado Livre", "https://www.mercadolivre.com.br/console-playstation-5-slim-edico-digital-1tb-branco-sony/p/MLB29001054"}
                });

        createProduct(productService, "TLOU-PART-I-PS5", "The Last of Us Part I PS5",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/367165/the-last-of-us-part-i-para-ps5-naughty-dog-pre-venda"},
                        {"Carrefour", "https://www.carrefour.com.br/the-last-of-us-part-i-ps5-mp930959127/p"}
                });

        createProduct(productService, "DUALSENSE-MIDNIGHT-BLACK", "Controle DualSense Midnight Black",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/161471/controle-sony-dualsense-ps5-sem-fio-midnight-black-3006452"},
                        {"Carrefour", "https://www.carrefour.com.br/produto/controle-sem-fio-dualsense-midnight-black-para-ps-pc-e-dispositivos-moveis-329440435"}
                });

        createProduct(productService, "ECHO-DOT-5", "Echo Dot 5 Geracao",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/467286/echo-dot-5-geracao-amazon-com-alexa-smart-speaker-branca"},
                        {"Mercado Livre", "https://www.mercadolivre.com.br/echo-dot-5a-geraco-com-alexa-smart-speaker-som-potente-cor-azul-marinho/p/MLB41145644"}
                });

        createProduct(productService, "AIRPODS-PRO-2-USBC", "AirPods Pro 2 USB-C",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/506153/airpods-pro-apple-2-geracao-com-estojo-de-recarga-magsafe-usb-c-branco?seller_offer_id=30374132"},
                        {"Carrefour", "https://www.carrefour.com.br/apple-airpods-pro-2a-geracao-usb-c-original-novo-mp956536056/p"}
                });

        createProduct(productService, "IPHONE-15-128GB", "iPhone 15 128GB",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/519143/apple-iphone-15-128gb-quadriband-6-1-camera-dupla-48mp-preto-mtp03br-a?origem=342"},
                        {"Mercado Livre", "https://www.mercadolivre.com.br/apple-iphone-15-128-gb-preto-distribuidor-autorizado/p/MLB1027172677"}
                });

        createProduct(productService, "GALAXY-A55-256GB", "Samsung Galaxy A55 5G 256GB",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/541940/smartphone-samsung-galaxy-a55-5g-256gb-8gb-ram-camera-tripla-50mp-tela-6-6-super-amoled-azul-claro"},
                        {"Mercado Livre", "https://www.mercadolivre.com.br/samsung-galaxy-a55-5g-dual-sim-256-gb-azul-escuro-8-gb-ram/p/MLB34731718"}
                });

        createProduct(productService, "SMART-TV-SAMSUNG-50-4K", "Smart TV Samsung 50 Crystal UHD 4K",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/871638/samsung-smart-tv-50-crystal-uhd-4k-u8600f-2025-xbox-cloud-gaming-canais-gratuitos-alexa-50"},
                        {"Mercado Livre", "https://www.mercadolivre.com.br/smart-tv-50-samsung-lh50bedhvggxzd-led-crystal-uhd-4k-hdr/p/MLB39022974"}
                });

        createProduct(productService, "NINTENDO-SWITCH-OLED", "Nintendo Switch OLED",
                new String[][]{
                        {"Mercado Livre", "https://produto.mercadolivre.com.br/MLB-3859873779-console-nintendo-switch-oled-64gb-branco-_JM"},
                        {"Kabum", "https://www.kabum.com.br/produto/308190/console-nintendo-switch-oled-branco"}
                });

        createProduct(productService, "SSD-KINGSTON-NV2-1TB", "SSD Kingston NV2 1TB",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/380745/ssd-1-tb-kingston-nv2-m-2-2280-pcie-nvme-leitura-3500-mb-s-e-gravacao-2100-mb-s-snv2s-1000g"},
                        {"Pichau", "https://www.pichau.com.br/ssd-kingston-nv2-1tb-m-2-2280-pcie-nvme-leitura-3500mb-s-gravacao-2100mb-s-snv2s-1000g"}
                });

        createProduct(productService, "MOUSE-LOGITECH-G203", "Mouse Logitech G203 Lightsync",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/166771/mouse-logitech-gamer-g203-lightsync-rgb-com-fio-usb-8000-dpi/1000"},
                        {"Carrefour", "https://www.carrefour.com.br/produto/mouse-gamer-logitech-g0-lightsync-rgb-azul-329990328"}
                });

        createProduct(productService, "JBL-GO-4", "JBL Go 4",
                new String[][]{
                        {"Kabum", "https://www.kabum.com.br/produto/587801/caixa-de-som-portatil-jbl-go-4-bluetooth-4-2w-rms-ate-7h-preto-jblgo4blk"},
                        {"Mercado Livre", "https://www.mercadolivre.com.br/alto-falante-jbl-go-4-portatil-com-bluetooth-preto/p/MLB36864174"}
                });
    }

    private static void createProduct(ProductService productService, String sku, String name, String[][] links) {
        Product product = new Product(sku, name, null);
        for (String[] link : links) {
            product.addLink(link[0], link[1]);
        }
        productService.create(product);
    }
}
