package cn.passport.control;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;
final class ControlSurface extends View {
 final MainActivity activity;Layout layout;final Paint paint=new Paint(3);final Map<Integer,Layout.Control> fingers=new HashMap<>();final Map<Integer,PointF> points=new HashMap<>();
 ControlSurface(MainActivity a){super(a);activity=a;setFocusable(true);setContentDescription("多点触控控制面板；仅在卡片握手通过后发送");}
 void setLayout(Layout l){release();layout=l;invalidate();}
 void release(){fingers.clear();points.clear();activity.link.release();invalidate();}
 RectF rect(Layout.Control c){float pad=6;return new RectF(c.x*getWidth()+pad,c.y*getHeight()+pad,(c.x+c.w)*getWidth()-pad,(c.y+c.h)*getHeight()-pad);}
 boolean enabled(Layout.Control c){return activity.allowed(c);}
 @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(layout==null)return;
  for(Layout.Control c:layout.controls){RectF r=rect(c);boolean held=fingers.containsValue(c);paint.setColor(!enabled(c)?Color.rgb(33,40,50):held?Color.rgb(75,213,181):Color.rgb(41,56,69));canvas.drawRoundRect(r,12,12,paint);
   paint.setColor(enabled(c)?Color.rgb(231,239,244):Color.rgb(103,115,130));paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(Math.min(18*getResources().getDisplayMetrics().scaledDensity,r.width()*.28f));canvas.drawText(c.label,r.centerX(),r.centerY()+paint.getTextSize()*.35f,paint);
   if(c.type.equals("stick")){float radius=Math.min(r.width(),r.height())*.27f;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);paint.setColor(0x6668ddc1);canvas.drawCircle(r.centerX(),r.centerY(),radius,paint);paint.setStyle(Paint.Style.FILL);PointF p=points.get(c.action);paint.setColor(0xff8ee4d0);canvas.drawCircle(r.centerX()+(p==null?0:p.x*radius),r.centerY()+(p==null?0:-p.y*radius),10,paint);}
  }
 }
 void update(Layout.Control c,float x,float y){if(c.type.equals("button"))return;RectF r=rect(c);float nx,ny;if(c.type.equals("stick")){float radius=Math.min(r.width(),r.height())*.35f;nx=(x-r.centerX())/radius;ny=(r.centerY()-y)/radius;float len=(float)Math.hypot(nx,ny);if(len>1){nx/=len;ny/=len;}if(len<c.deadzone)nx=ny=0;}
  else{nx=Math.max(0,Math.min(1,(r.bottom-y)/r.height()));if(nx<c.deadzone)nx=0;ny=0;}points.put(c.action,new PointF(nx,ny));activity.link.send(3,c.action,Math.round(nx*32767),Math.round(ny*32767));}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){if(layout==null)return true;int mask=e.getActionMasked(),idx=e.getActionIndex(),id=e.getPointerId(idx);
  if(mask==MotionEvent.ACTION_CANCEL){release();return true;}
  if(mask==MotionEvent.ACTION_DOWN||mask==MotionEvent.ACTION_POINTER_DOWN){for(Layout.Control c:layout.controls)if(rect(c).contains(e.getX(idx),e.getY(idx))&&!fingers.containsValue(c)&&enabled(c)){fingers.put(id,c);if(c.type.equals("button"))activity.link.send(2,c.action,1,0);else update(c,e.getX(idx),e.getY(idx));break;}}
  if(mask==MotionEvent.ACTION_MOVE)for(int i=0;i<e.getPointerCount();i++){Layout.Control c=fingers.get(e.getPointerId(i));if(c!=null)update(c,e.getX(i),e.getY(i));}
  if(mask==MotionEvent.ACTION_UP||mask==MotionEvent.ACTION_POINTER_UP){Layout.Control c=fingers.remove(id);if(c!=null){points.remove(c.action);activity.link.send(c.type.equals("button")?2:3,c.action,0,0);}performClick();}invalidate();return true;
 }
 @Override public boolean performClick(){super.performClick();return true;}
}
