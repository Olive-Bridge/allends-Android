import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** 안드로이드가 알고 있는 나라 이름을 7개 언어로 찍는다. title-fonts.sh 가 에뮬레이터에서 돌린다. */
public final class CountryNames {
    public static void main(String[] codes) {
        StringBuilder names = new StringBuilder();
        for (String language : new String[] {"ko", "en", "es", "pt", "zh-Hans", "zh-Hant", "fr"}) {
            for (String code : codes) {
                Locale country = new Locale.Builder().setRegion(code).build();
                names.append(language).append('\t').append(code).append('\t');
                names.append(country.getDisplayCountry(Locale.forLanguageTag(language))).append('\n');
            }
        }
        byte[] bytes = names.toString().getBytes(StandardCharsets.UTF_8);
        System.out.write(bytes, 0, bytes.length);
        System.out.flush();
    }
}
