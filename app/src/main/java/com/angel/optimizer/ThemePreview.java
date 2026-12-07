package com.angel.optimizer;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Draws a small illustrative launcher preview with no visible launcher brand. */
final class ThemePreview extends View {
    private final int theme;private final Paint p=new Paint(3);
    private final int[][] palette={{0xff314b7a,0xff151b38},{0xff2a4a4c,0xff11282d},{0xff272c33,0xff14171b},{0xff252525,0xff050505},{0xff67429d,0xff171144},{0xff825540,0xff201723},{0xff326f6f,0xff202b62}};
    ThemePreview(Context c,int theme){super(c);this.theme=theme;setContentDescription("Illustrative preview");}
    @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<2||h<2)return;c.save();c.scale(w/160f,h/90f);RectF screen=new RectF(1,1,159,89);p.setShader(new LinearGradient(0,0,160,90,palette[theme],null,Shader.TileMode.CLAMP));c.drawRoundRect(screen,8,8,p);p.setShader(null);p.setColor(0x6696e5ed);c.drawRoundRect(9,10,43,14,2,2,p);c.drawRoundRect(130,10,151,14,2,2,p);if(theme==0||theme==5||theme==6){p.setColor(0x26b9e9ff);c.drawRoundRect(9,20,151,43,5,5,p);p.setColor(0x667ee4dc);c.drawRoundRect(15,30,65,34,2,2,p);}float y=(theme==0||theme==5||theme==6)?49:32;int[] colors={0xff7f92bf,0xff56caba,0xffbaa4f3,0xffedaf82,0xff7b9dcf};for(int i=0;i<5;i++){p.setColor(0x748eb7dc);c.drawRoundRect(9+i*29,y,34+i*29,y+18,4,4,p);p.setColor(colors[i]);c.drawRoundRect(17+i*29,y+5,26+i*29,y+13,3,3,p);}p.setColor(0x667fe0e8);c.drawRoundRect(9,y+23,50,y+26,2,2,p);p.setColor(0x3f91b7d6);for(int i=0;i<5;i++)c.drawRoundRect(9+i*29,y+30,34+i*29,Math.min(85,y+41),3,3,p);c.restore();}
}
