# Notebook Diary (Android)

यो Android Studio/Gradle project हो। package: `com.devkumar.notebookdiary`

## हालको संस्करणमा भएका सुविधा
- धेरै diary pages: create, open, rename, delete
- लेखाइ स्वतः स्थानीय रूपमा save
- PIN setup र app खोल्दा PIN unlock
- Gallery बाट फोटो छानेर हालको पानामै राख्ने
- Camera preview बाट फोटो लिएर हालको पानामै राख्ने
- फोटो app को private storage मा copy भएर सुरक्षित रहने
- ML Kit on-device OCR: English (Latin) र Devanagari text
- OCR बाट आएको text हालको पानाको editable text मा थपिने
- फोटो पानाभित्र width अनुसार देखिने

## महत्त्वपूर्ण सीमाहरू
- Camera Preview API ले केही फोनमा full-resolution फोटो नदिन सक्छ; यो पहिलो build को सरल camera implementation हो।
- ML Kit OCR मुख्यतः printed/clear text का लागि हो। नेपाली हस्तलेखनको पहिचान सुनिश्चित छैन; नतिजा जाँचेर सच्याउनुहोस्।
- OCR का लागि पहिलो पटक सम्बन्धित ML Kit model डाउनलोड हुन सक्छ; त्यसैले पहिलो OCR प्रयोगमा इन्टरनेट चाहिन सक्छ। मोडेल उपलब्ध भएपछि on-device processing हुन्छ।
- अंग्रेजीबाट नेपालीमा अनुवाद सुविधा यस build मा अझै जोडिएको छैन। अनुवादका लागि छुट्टै translation service/API वा supported on-device language model चाहिन्छ; API key बिना पूर्ण अनुवादलाई offline भनेर दाबी गरिएको छैन।
- `FontFamily.Cursive` ले Android मा उपलब्ध cursive font प्रयोग गर्छ; नेपाली अक्षरको handwritten look फोनअनुसार फरक हुन सक्छ।
- PIN hash SharedPreferences मा राखिन्छ; यो प्रारम्भिक privacy lock हो, high-security vault होइन।
- यो source project हो; यहाँ APK build गरेर device मा install test गरिएको छैन। GitHub Actions build सफल भएपछि artifact डाउनलोड गरेर परीक्षण गर्नुहोस्।

## Termux बाट push
पहिले यो folder `~/NotebookDiary` मा राख्नुहोस्। त्यसपछि आफ्नो पहिल्यै सेट भएको GitHub remote प्रयोग गरेर:

```bash
cd ~/NotebookDiary
git add .
git commit -m "Add Notebook Diary app"
git push
```

यदि branch `main` होइन भने आफ्नो existing branch प्रयोग गर्नुहोस्. GitHub Actions को Actions tab मा build workflow हेर्नुहोस्. सफल भएपछि `NotebookDiary-debug` artifact डाउनलोड गर्नुहोस्.

## Build locally
```bash
gradle :app:assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`
