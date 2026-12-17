package winter.flurry;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.function.Consumer;

// Local text entry and confirmation dialogs share the city picker's visual style.
final class Sheet {
 static Dialog show(Screen s,String heading,String note,String placeholder,String initial,
                    String negative,String positive,Consumer<String> accept,Runnable closed){
  Dialog dialog=new Dialog(s,android.R.style.Theme_Material_Dialog_NoActionBar);
  Window window=dialog.getWindow();
  window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  window.setGravity(Gravity.BOTTOM);window.setDimAmount(.64f);
  window.setWindowAnimations(R.style.PanelMotion);
  window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|
    (placeholder==null?WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN:
     WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE));
  int gap=s.dp(12),pad=s.dp(20);
  ScrollView scroll=new ScrollView(s);scroll.setPadding(gap,0,gap,gap);
  LinearLayout body=new LinearLayout(s);body.setOrientation(LinearLayout.VERTICAL);
  body.setPadding(pad,pad,pad,pad);body.setBackground(s.round(0xff19191b,32));
  scroll.addView(body);
  TextView title=s.label(heading,24);title.setGravity(Gravity.START);body.addView(title);
  TextView help=s.label(note,15);help.setTextColor(0xffc7c7cb);
  help.setGravity(Gravity.START);help.setPadding(0,gap,0,pad);body.addView(help);
  EditText field=new EditText(s);
  if(placeholder!=null){
   field.setSingleLine();field.setHint(placeholder);field.setTextColor(-1);
   field.setHintTextColor(0xff929297);field.setBackground(s.round(0xff0a0a0c,20));
   field.setPadding(pad,0,pad,0);field.setTextSize(17);
   field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
   field.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
   field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
   field.setText(initial);field.setSelectAllOnFocus(true);
   body.addView(field,-1,s.dp(56));
  }
  Runnable submit=()->{
   String text=field.getText().toString().trim();
   if(placeholder!=null&&text.isEmpty()){field.setError(placeholder);return;}
   dialog.dismiss();accept.accept(text);
  };
  field.setOnEditorActionListener((v,id,event)->{
   if(id!=EditorInfo.IME_ACTION_DONE)return false;
   submit.run();return true;
  });
  LinearLayout row=new LinearLayout(s);
  TextView cancel=s.action(negative,dialog::dismiss),confirm=s.action(positive,submit);
  confirm.setBackground(s.round(s.red,28));
  row.addView(cancel,new LinearLayout.LayoutParams(0,s.dp(54),1));
  row.addView(new Space(s),gap,1);
  row.addView(confirm,new LinearLayout.LayoutParams(0,s.dp(54),1.1f));
  if(placeholder!=null)row.setPadding(0,pad,0,0);
  body.addView(row);dialog.setContentView(scroll);
  dialog.setCanceledOnTouchOutside(true);
  dialog.setOnDismissListener(d->{
   if(s.activeSheet==dialog){s.activeSheet=null;Storm.pauseForInput(false);}
   if(closed!=null)closed.run();
  });
  if(placeholder!=null)field.requestFocus();
  s.activeSheet=dialog;dialog.show();
  window.setLayout(Math.min(s.getResources().getDisplayMetrics().widthPixels,s.dp(520)),-2);
  Storm.pauseForInput(true);
  return dialog;
 }
}
