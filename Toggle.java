package winter.flurry;
import android.content.res.ColorStateList;
import android.widget.Switch;

final class Toggle extends Switch {
 Toggle(Screen screen){
  super(screen);
  setClickable(true);
  setFocusable(true);
  setShowText(false);
  setSwitchPadding(screen.dp(12));
  setSwitchMinWidth(screen.dp(48));
  setPadding(screen.dp(16),0,screen.dp(16),0);
  setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);
  setBackground(screen.round(0xff202022,22));
  setThumbTintList(ColorStateList.valueOf(0xffffffff));
  setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{screen.red,0xff65656b}));
 }
}
