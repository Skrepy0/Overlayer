import java.awt.image.BufferedImage;
import java.io.*;
import java.awt.color.ICC_Profile;
import javax.imageio.ImageIO;

public class ReleaseImageSmoke {
    public static void main(String[] args) throws Exception {
        BufferedImage image = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 0xff2a66bb);
        for (String format : new String[] {"png", "jpg", "bmp", "gif", "tiff"}) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            if (!ImageIO.write(image, format, bytes)) throw new AssertionError("Missing fixture writer: " + format);
            BufferedImage decoded = com.icafe4j.image.ImageIO.read(new ByteArrayInputStream(bytes.toByteArray()));
            if (decoded == null || decoded.getWidth() != 3 || decoded.getHeight() != 2) throw new AssertionError(format);
            System.out.println("PASS decode " + format);
        }
        try (InputStream input = ReleaseImageSmoke.class.getResourceAsStream("/resources/CMYK Profiles/USWebCoatedSWOP.icc")) {
            if (input == null || ICC_Profile.getInstance(input).getNumComponents() != 4) throw new AssertionError("CMYK profile");
        }
        System.out.println("PASS CMYK profile loads with four components (not a CMYK image decode test)");
    }
}