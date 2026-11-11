package it.rubricacommerciale.android;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends ComponentActivity {
  private EditText company, person, role, email, phone, notes, website;
  private TextView status;
  private ImageView photoPreview;
  private Uri currentPhoto;
  private byte[] pendingCsv;
  private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
      if(Boolean.TRUE.equals(ok) && currentPhoto != null) readPhoto(currentPhoto);
      else setStatus("Fotografia annullata.");
  });
  private final ActivityResultLauncher<String> pickPhoto = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
      if(uri != null) { currentPhoto = uri; readPhoto(uri); }
  });
  private final ActivityResultLauncher<Intent> exportFile = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
      if(result.getResultCode() == Activity.RESULT_OK && result.getData()!=null && result.getData().getData()!=null && pendingCsv!=null) {
          try(OutputStream out = getContentResolver().openOutputStream(result.getData().getData())) {
              if(out==null) throw new IllegalStateException("File non scrivibile");
              out.write(pendingCsv); out.flush();
              setStatus("CSV salvato. Importalo nel CRM con la macro Excel.");
              Toast.makeText(this,"Contatto esportato",Toast.LENGTH_LONG).show();
          } catch(Exception e) { setStatus("Errore nel salvataggio: " + e.getMessage()); }
      }
  });

  @Override public void onCreate(Bundle state) {
      super.onCreate(state);
      ScrollView scroller = new ScrollView(this);
      LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(18),dp(24),dp(18),dp(36));
      box.setBackgroundColor(Color.rgb(244,247,250)); scroller.addView(box); setContentView(scroller);
      TextView title = new TextView(this); title.setText("Rubrica commerciale · V5.2");title.setTextSize(25);title.setTypeface(null,Typeface.BOLD);title.setTextColor(Color.rgb(20,47,67));box.addView(title);
      TextView desc = new TextView(this);desc.setText("Scansiona un biglietto oppure inserisci un'azienda manualmente. Solo la ragione sociale è obbligatoria.");desc.setTextSize(14);desc.setPadding(0,dp(8),0,dp(14));box.addView(desc);
      Button camera = button(box,"📷  Scansiona biglietto");camera.setOnClickListener(v -> openCamera());
      Button gallery = button(box,"Scegli una foto esistente");gallery.setOnClickListener(v -> pickPhoto.launch("image/*"));
      Button manual = button(box,"Nuovo contatto manuale (pulisci campi)");manual.setOnClickListener(v -> clear());
      photoPreview = new ImageView(this);photoPreview.setAdjustViewBounds(true);photoPreview.setMaxHeight(dp(180));box.addView(photoPreview);
      company = field(box,"Ragione sociale *",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
      person = field(box,"Nome e cognome referente (facoltativo)",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
      role = field(box,"Ruolo (facoltativo)",InputType.TYPE_CLASS_TEXT);
      email = field(box,"Email — anche info@ generico (facoltativa)",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
      phone = field(box,"Telefono (facoltativo)",InputType.TYPE_CLASS_PHONE);
      website = field(box,"Sito web (facoltativo)",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
      notes = field(box,"Note commerciali (facoltative)",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE); notes.setMinLines(2);
      Button save = button(box,"✓  Salva contatto per CRM");save.setOnClickListener(v -> saveCsv());
      status=new TextView(this);status.setTextSize(13);status.setPadding(0,dp(16),0,0);box.addView(status);
      TextView credits = new TextView(this);
      credits.setText("Developed by Luca De Corinti");
      credits.setTextSize(12);
      credits.setTextColor(Color.rgb(91, 108, 120));
      credits.setGravity(Gravity.CENTER);
      credits.setPadding(0, dp(24), 0, dp(12));
      box.addView(credits);
      setStatus("I dati OCR rimangono sul telefono. Conferma o correggi i campi prima di esportare.");
  }
  private int dp(int n) { return (int)(getResources().getDisplayMetrics().density*n); }
  private Button button(LinearLayout box,String value) {
      Button b=new Button(this);b.setText(value);b.setAllCaps(false);box.addView(b);return b;
  }
  private EditText field(LinearLayout box,String hint,int inputType) {
      TextView l=new TextView(this);l.setText(hint);l.setTypeface(null,Typeface.BOLD);l.setTextSize(13);l.setPadding(0,dp(12),0,dp(3));box.addView(l);
      EditText e=new EditText(this);e.setSingleLine((inputType&InputType.TYPE_TEXT_FLAG_MULTI_LINE)==0);e.setTextSize(16);e.setInputType(inputType);e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(38,85,109)));box.addView(e);return e;
  }
  private void setStatus(String s) { if(status!=null) status.setText(s); }
  private void clear() {
      for(EditText e : new EditText[]{company,person,role,email,phone,website,notes})e.setText("");
      currentPhoto=null;photoPreview.setImageDrawable(null);setStatus("Inserimento manuale: basta compilare Ragione sociale. Email info@ e altri campi sono facoltativi.");
  }
  private void openCamera() {
      try {
          File dir = new File(getCacheDir(),"photos");if(!dir.exists()&&!dir.mkdirs())throw new Exception("Cartella foto non disponibile");
          File tmp=File.createTempFile("biglietto_",".jpg",dir);
          currentPhoto=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",tmp);
          takePicture.launch(currentPhoto);
      } catch(Exception ex) { setStatus("Fotocamera non disponibile: "+ex.getMessage()); }
  }
  private void readPhoto(Uri uri) {
      try {
          photoPreview.setImageURI(uri);
          setStatus("Lettura OCR in corso sul telefono...");
          InputImage img=InputImage.fromFilePath(this,uri);
          TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(img)
              .addOnSuccessListener(text -> {
                  try { interpret(text); }
                  catch (Exception ex) {
                      android.util.Log.e("RubricaCommerciale", "Errore interpretazione OCR", ex);
                      setStatus("La foto è stata letta ma alcuni dati non sono stati interpretati. " +
                          "Puoi compilare i campi manualmente. Dettaglio: " + ex.getClass().getSimpleName());
                  }
              })
              .addOnFailureListener(ex -> setStatus("Lettura non riuscita: " + ex.getMessage()+". Puoi compilare manualmente."));
      } catch(Exception ex) {setStatus("Immagine non leggibile: "+ex.getMessage());}
  }
  private void interpret(Text text) {
      List<String> lines=new ArrayList<>();
      for(Text.TextBlock block:text.getTextBlocks())for(Text.Line line:block.getLines()) {
          String value=line.getText().trim();if(!value.isEmpty())lines.add(value);
      }
      if(lines.isEmpty()) {setStatus("Nessun testo riconosciuto. Compila i campi manualmente.");return;}
      String all=String.join("\n",lines);
      String mail=find(all,"(?i)[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}");
      if(!mail.isEmpty()) email.setText(mail.toLowerCase(Locale.ROOT));
      String site=find(all,"(?i)(?:https?://)?(?:www\\.)[A-Z0-9.-]+\\.[A-Z]{2,}(?:/[^\\s]*)?");
      if(!site.isEmpty())website.setText(site);
      // Numeri espliciti con prefissi tel/cell/mobile: evita P.IVA e CAP.
      String p=find(all,"(?im)(?:tel(?:efono)?|cell(?:ulare)?|mobile|mob|phone|t\\.)\\s*[:.]?\\s*(\\+?\\d[\\d\\s().-]{6,}\\d)",1);
      if(!p.isEmpty())phone.setText(p.trim());
      // Ragione sociale: assegna solo se esistono indicatori societari riconoscibili.
      for(String line:lines) {
          if(line.matches("(?i).*\\b(s\\.?r\\.?l\\.?|s\\.?p\\.?a\\.?|s\\.?n\\.?c\\.?|s\\.?a\\.?s\\.?|societ[aà]|group|gruppo)\\b.*")) {
              company.setText(line); break;
          }
      }
      // Prova a riconoscere i nomi, senza inserire congetture a bassa affidabilita'.
      NameMatch nm = guessPerson(lines, s(company));
      String nameFeedback;
      if(!nm.name.isEmpty() && nm.score >= 5 && s(person).isEmpty()) {
          person.setText(nm.name);
          nameFeedback = "Referente proposto: " + nm.name + " (verifica prima di salvare).";
      } else if(!nm.name.isEmpty()) {
          nameFeedback = "Possibile referente: " + nm.name + ". Inseriscilo manualmente se corretto.";
      } else {
          nameFeedback = "Referente non individuato: puoi inserirlo manualmente o lasciarlo vuoto.";
      }
      setStatus("Testo riconosciuto ("+lines.size()+" righe). " + nameFeedback + " Controlla tutti i campi.\n\nTESTO LETTO:\n"+all);
  }

  private static class NameMatch {
      final String name;
      final int score;
      NameMatch(String name, int score) { this.name = name; this.score = score; }
  }
  private NameMatch guessPerson(List<String> lines, String detectedCompany) {
      // Evita flag Unicode non uniformemente supportati tra le versioni Android.
      // Ogni candidato viene valutato individualmente: un errore non blocca l'OCR.
      NameMatch best = new NameMatch("", -100);
      String companyLower = detectedCompany == null ? "" : detectedCompany.toLowerCase(Locale.ITALIAN);
      for (int i=0; i<lines.size(); i++) {
          try {
              String original=lines.get(i).trim();
              String candidate=original.replaceFirst("(?i)^(?:dott\\.?ssa?|dr\\.?|ing\\.?|arch\\.?|sig\\.?ra?|avv\\.?|geom\\.?|prof\\.?)\\s+", "").trim();
              String[] tokens=candidate.split("\\s+");
              if(tokens.length < 2 || tokens.length > 3 || candidate.length() > 52) continue;
              boolean valid=true;
              for(String token:tokens) {
                  if(token.length()<2 || token.length()>22) {valid=false;break;}
                  for(int k=0;k<token.length();k++) {
                      char c=token.charAt(k);
                      if(!Character.isLetter(c) && c!=39 && c!='-' && c!='’') {valid=false;break;}
                  }
              }
              if(!valid)continue;
              String lower=candidate.toLowerCase(Locale.ITALIAN);
              if(!companyLower.isEmpty() && (lower.equals(companyLower) || companyLower.contains(lower)))continue;
              String[] banned={"srl","spa","snc","sas","società","gruppo","group","azienda","industria","officine","ambiente","ecologia","servizi","trasporti","commerciale","responsabile","direttore","ufficio","marketing","vendite","sales","amministrazione","produzione","quality","manager","presidente","consulente","tecnico","tecnologie","italia","italy","engineering","via","viale","piazza","corso","telefono","cellulare","email","contatti","studio","divisione"};
              boolean excluded=false;
              for(String word:tokens) for(String bad:banned) if(word.equalsIgnoreCase(bad)) excluded=true;
              if(excluded)continue;
              int score=0;
              if(i<=4)score+=2;
              if(i<=1)score++;
              if(!candidate.equals(original))score+=5;
              boolean titleCase=true;
              for(String token:tokens) if(!Character.isUpperCase(token.charAt(0)))titleCase=false;
              if(titleCase)score+=2;
              if(i+1<lines.size() && isRoleLine(lines.get(i+1)))score+=4;
              if(i>0 && isRoleLine(lines.get(i-1)))score+=3;
              if(i+1<lines.size() && lines.get(i+1).contains("@"))score++;
              if(i>0 && lines.get(i-1).contains("@"))score++;
              if(score>best.score)best=new NameMatch(candidate,score);
          } catch(Exception ignored) {
              android.util.Log.w("RubricaCommerciale","Riga OCR ignorata",ignored);
          }
      }
      return best;
  }
  private boolean isRoleLine(String line) {
      String lower=line.toLowerCase(Locale.ITALIAN);
      String[] words={"responsabile","direttore","titolare","amministratore","commerciale","sales","manager","ufficio","acquisti","purchasing","ceo","cfo","coo","tecnico","engineering","business development","presidente","consulente","agente"};
      for(String word:words)if(lower.contains(word))return true;
      return false;
  }

  private String find(String content,String regex) { return find(content,regex,0); }
  private String find(String content,String regex,int group) {
      Matcher m=Pattern.compile(regex).matcher(content);
      return m.find()?m.group(group).trim():"";
  }
  private String s(EditText e) {return e.getText().toString().trim();}
  private String csv(String x) {return "\""+x.replace("\r"," ").replace("\n"," ").replace("\"","\"\"")+"\"";}
  private void saveCsv() {
      String org=s(company);if(org.isEmpty()) {company.setError("La ragione sociale è obbligatoria");company.requestFocus();return;}
      String mail=s(email);
      if(!mail.isEmpty()&&!Pattern.matches("(?i)^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",mail)) {
          email.setError("Controlla l'indirizzo email");email.requestFocus();return;
      }
      String now=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",Locale.US).format(new Date());
      String[] vals={now,org,s(person),s(role),mail,s(phone),s(notes),s(website),"Android ML Kit V5.2"};
      StringBuilder content=new StringBuilder("created_at;company;person;role;email;phone;notes;website;source\r\n");
      for(int i=0;i<vals.length;i++) {if(i>0)content.append(';');content.append(csv(vals[i]));}content.append("\r\n");
      pendingCsv=("\uFEFF"+content).getBytes(StandardCharsets.UTF_8);
      Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);
      intent.setType("text/csv");
      intent.putExtra(Intent.EXTRA_TITLE,"CRM_CONTATTO_"+new SimpleDateFormat("yyyyMMdd_HHmmss_SSS",Locale.US).format(new Date())+".csv");
      exportFile.launch(intent);
  }
}
