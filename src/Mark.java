import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Package the circular EL monogram master for desktop, Android, and the web. Run in src/. */
class Mark {
 static BufferedImage resize(BufferedImage src,int size){
  BufferedImage im=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
  Graphics2D g=im.createGraphics();
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
  g.drawImage(src,0,0,size,size,null);g.dispose();return im;
 }
 static byte[] tile(BufferedImage src,int size)throws Exception{
  int n=size*4;
  BufferedImage im=new BufferedImage(n,n,BufferedImage.TYPE_INT_ARGB);
  Graphics2D g=im.createGraphics();
  g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
  g.fill(new RoundRectangle2D.Double(0,0,n,n,n*.42,n*.42));
  g.setComposite(AlphaComposite.SrcIn);
  g.drawImage(src,0,0,n,n,null);g.dispose();
  im=resize(resize(im,size*2),size);
  ByteArrayOutputStream png=new ByteArrayOutputStream();
  ImageIO.write(im,"png",png);
  return png.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  BufferedImage src=ImageIO.read(Paths.get("EL-Ring.png").toFile());
  if(src.getHeight()!=src.getWidth())throw new IllegalArgumentException("Square master expected");
  int[] sizes={256,128,96,64,48,40,32,24,20,16};
  ByteBuffer dir=ByteBuffer.allocate(6+16*sizes.length).order(ByteOrder.LITTLE_ENDIAN);
  dir.putShort((short)0).putShort((short)1).putShort((short)sizes.length);
  ByteArrayOutputStream payload=new ByteArrayOutputStream();
  for(int s:sizes){
   byte[] png=tile(src,s);
   if(s==256)Files.write(Paths.get("relay.png"),png);
   if(s==48)Files.write(Paths.get("favicon-48.png"),png);
   dir.put((byte)s).put((byte)s).putShort((short)0).putShort((short)1).putShort((short)32).putInt(png.length).putInt(dir.capacity()+payload.size());
   payload.write(png);
  }
  try(var out=Files.newOutputStream(Paths.get("relay.ico"))){out.write(dir.array());payload.writeTo(out);}
 }
}
