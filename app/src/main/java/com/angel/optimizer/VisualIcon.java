package com.angel.optimizer;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Lightweight vector artwork, drawn locally; no bitmap or network dependency. */
final class VisualIcon extends View {
    private final String kind; private final int tint; private final Paint p=new Paint(3);
    VisualIcon(Context c,String kind,int tint){super(c);this.kind=kind;this.tint=tint;setContentDescription(null);}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);canvas.save();float side=Math.min(getWidth(),getHeight());canvas.translate((getWidth()-side)/2,(getHeight()-side)/2);canvas.scale(side/100f,side/100f);p.setColor(tint);p.setStrokeWidth(4.5f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
        switch(kind){case "tv": canvas.drawRoundRect(14,19,86,68,8,8,p);canvas.drawLine(36,80,64,80,p);canvas.drawLine(50,68,50,80,p);break;
        case "scan":p.setColor(0x2445e4d0);p.setStyle(Paint.Style.FILL);canvas.drawCircle(50,50,47,p);p.setColor(0x3945e4d0);canvas.drawCircle(50,50,39,p);p.setStyle(Paint.Style.STROKE);p.setColor(tint);canvas.drawRoundRect(24,31,76,63,5,5,p);canvas.drawLine(41,72,59,72,p);canvas.drawLine(50,63,50,72,p);break;
        case "home":Path home=new Path();home.moveTo(13,48);home.lineTo(50,17);home.lineTo(87,48);home.moveTo(24,41);home.lineTo(24,83);home.lineTo(76,83);home.lineTo(76,41);canvas.drawPath(home,p);break;
        case "themes":canvas.drawRoundRect(18,19,82,81,11,11,p);canvas.drawLine(22,65,80,34,p);canvas.drawCircle(40,38,8,p);break;
        case "settings":canvas.drawCircle(50,50,27,p);canvas.drawCircle(50,50,11,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;canvas.drawLine(50+(float)Math.cos(a)*27,50+(float)Math.sin(a)*27,50+(float)Math.cos(a)*37,50+(float)Math.sin(a)*37,p);}break;
        case "shield":Path sh=new Path();sh.moveTo(50,14);sh.lineTo(80,29);sh.lineTo(76,60);sh.quadTo(70,78,50,88);sh.quadTo(30,78,24,60);sh.lineTo(20,29);sh.close();canvas.drawPath(sh,p);canvas.drawLine(37,51,47,61,p);canvas.drawLine(47,61,65,41,p);break;
        default:canvas.drawLine(24,50,76,50,p);canvas.drawLine(58,32,76,50,p);canvas.drawLine(58,68,76,50,p);}
        canvas.restore();}
}
