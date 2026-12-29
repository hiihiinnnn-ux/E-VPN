import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
class Mark {
 public static void main(String[] args)throws Exception {
  BufferedImage im=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
  Graphics2D g=im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  g.setPaint(new GradientPaint(0,0,new Color(0x494949),150,245,new Color(0x121212)));
  g.fillRoundRect(0,0,256,256,70,70);
  g.translate(128,128);g.shear(-.31,0);g.setPaint(new GradientPaint(0,-65,Color.WHITE,0,60,new Color(0xbababa)));
  for(int i=-1;i<=1;i++){int h= i==0?134:i<0?78:105;g.fillRoundRect(i*42-15,56-h,30,h,10,10);}
  g.dispose();
  ImageIO.write(im,"png",Paths.get("relay.png").toFile());
  byte[] png=Files.readAllBytes(Paths.get("relay.png")); ByteBuffer b=ByteBuffer.allocate(22+png.length).order(ByteOrder.LITTLE_ENDIAN);
  b.putShort((short)0).putShort((short)1).putShort((short)1).putInt(0).putShort((short)1).putShort((short)32).putInt(png.length).putInt(22).put(png);
  Files.write(Paths.get("relay.ico"),b.array());
 }
}
