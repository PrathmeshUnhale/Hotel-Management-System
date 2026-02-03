package com.example.hotelmanagement.models;

import android.content.Context;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.utils.LanguageHelper;

/**
 * Extension of FoodItem that provides localized display names and descriptions
 * based on the current language setting.
 */
public class LocalizedMenuItem extends FoodItem {
    // Original English names - kept for database storage and reference
    private String nameEn;
    private String descriptionEn;
    private String categoryEn;
    
    // Cache for the current language to avoid repeated lookups
    private transient String cachedLanguage;
    private transient String cachedName;
    private transient String cachedDescription;
    private transient String cachedCategory;

    public LocalizedMenuItem(String id, String name, double price, String category, String imageUrl, boolean available, String description) {
        super(id, name, price, category, imageUrl, available, description);
        this.nameEn = name;
        this.descriptionEn = description;
        this.categoryEn = category;
    }
    
    /**
     * Get the localized name based on the current language context
     */
    public String getLocalizedName(Context context) {
        if (context == null) {
            return getName();
        }
        
        String currentLanguage = LanguageHelper.getLanguageCode(context);
        
        // Use cached value if language hasn't changed
        if (cachedLanguage != null && cachedLanguage.equals(currentLanguage) && cachedName != null) {
            return cachedName;
        }
        
        // Log debugging information
        System.out.println("Localizing name for: " + getName() + ", language: " + currentLanguage);
        
        // Return name according to language
        String result;
        switch (currentLanguage) {
            case LanguageHelper.LANGUAGE_SPANISH:
                result = getSpanishName(getName());
                break;
            case LanguageHelper.LANGUAGE_FRENCH:
                result = getFrenchName(getName());
                break;
            case LanguageHelper.LANGUAGE_MARATHI:
                result = getMarathiName(getName());
                break;
            case LanguageHelper.LANGUAGE_HINDI:
                result = getHindiName(getName());
                break;
            case LanguageHelper.LANGUAGE_ENGLISH:
            case LanguageHelper.LANGUAGE_SYSTEM:
            default:
                result = getName();
                break;
        }
        
        // Cache the result
        cachedLanguage = currentLanguage;
        cachedName = result;
        
        System.out.println("Localized name result: " + result);
        return result;
    }
    
    /**
     * Get the localized description based on the current language context
     */
    public String getLocalizedDescription(Context context) {
        if (context == null) {
            return getDescription();
        }
        
        String currentLanguage = LanguageHelper.getLanguageCode(context);
        
        // Use cached value if language hasn't changed
        if (cachedLanguage != null && cachedLanguage.equals(currentLanguage) && cachedDescription != null) {
            return cachedDescription;
        }
        
        // Return description according to language
        String result;
        switch (currentLanguage) {
            case LanguageHelper.LANGUAGE_SPANISH:
                result = getSpanishDescription(getDescription());
                break;
            case LanguageHelper.LANGUAGE_FRENCH:
                result = getFrenchDescription(getDescription());
                break;
            case LanguageHelper.LANGUAGE_MARATHI:
                result = getMarathiDescription(getDescription());
                break;
            case LanguageHelper.LANGUAGE_HINDI:
                result = getHindiDescription(getDescription());
                break;
            case LanguageHelper.LANGUAGE_ENGLISH:
            case LanguageHelper.LANGUAGE_SYSTEM:
            default:
                result = getDescription();
                break;
        }
        
        // Cache the result
        cachedLanguage = currentLanguage;
        cachedDescription = result;
        
        return result;
    }
    
    /**
     * Get the localized category based on the current language context
     */
    public String getLocalizedCategory(Context context) {
        if (context == null) {
            return getCategory();
        }
        
        String currentLanguage = LanguageHelper.getLanguageCode(context);
        String category = getCategory();
        
        // Use cached value if language hasn't changed
        if (cachedLanguage != null && cachedLanguage.equals(currentLanguage) && cachedCategory != null) {
            return cachedCategory;
        }
        
        // Return category according to language
        String result;
        switch (currentLanguage) {
            case LanguageHelper.LANGUAGE_SPANISH:
                result = getSpanishCategory(category);
                break;
            case LanguageHelper.LANGUAGE_FRENCH:
                result = getFrenchCategory(category);
                break;
            case LanguageHelper.LANGUAGE_MARATHI:
                result = getMarathiCategory(category);
                break;
            case LanguageHelper.LANGUAGE_HINDI:
                result = getHindiCategory(category);
                break;
            case LanguageHelper.LANGUAGE_ENGLISH:
            case LanguageHelper.LANGUAGE_SYSTEM:
            default:
                result = category;
                break;
        }
        
        // Cache the result
        cachedLanguage = currentLanguage;
        cachedCategory = result;
        
        return result;
    }
    
    /**
     * Reset the language cache to force new translations
     */
    public void resetLanguageCache() {
        cachedLanguage = null;
        cachedName = null;
        cachedDescription = null;
        cachedCategory = null;
    }
    
    // Translation helpers
    private String getSpanishName(String englishName) {
        // Common menu item name translations
        if (englishName.equals("Margherita Pizza")) return "Pizza Margarita";
        if (englishName.equals("Caesar Salad")) return "Ensalada César";
        if (englishName.equals("Chocolate Cake")) return "Pastel de Chocolate";
        if (englishName.equals("Cappuccino")) return "Capuchino";
        return englishName; // Default if no translation
    }
    
    private String getFrenchName(String englishName) {
        // Common menu item name translations
        if (englishName.equals("Margherita Pizza")) return "Pizza Margherita";
        if (englishName.equals("Caesar Salad")) return "Salade César";
        if (englishName.equals("Chocolate Cake")) return "Gâteau au Chocolat";
        if (englishName.equals("Cappuccino")) return "Cappuccino";
        return englishName; // Default if no translation
    }
    
    private String getMarathiName(String englishName) {
        // Indian food item name translations for Marathi
        if (englishName.equals("Masala Dosa")) return "मसाला डोसा";
        if (englishName.equals("Idli Sambar")) return "इडली सांबार";
        if (englishName.equals("Aloo Paratha")) return "आलू पराठा";
        if (englishName.equals("Poha")) return "पोहे";
        if (englishName.equals("Chole Bhature")) return "छोले भटुरे";
        
        if (englishName.equals("Paneer Tikka")) return "पनीर टिक्का";
        if (englishName.equals("Samosa")) return "समोसा";
        if (englishName.equals("Onion Bhaji")) return "कांदा भजी";
        if (englishName.equals("Paani Puri")) return "पाणी पुरी";
        if (englishName.equals("Dahi Puri")) return "दही पुरी";
        
        if (englishName.equals("Butter Chicken")) return "बटर चिकन";
        if (englishName.equals("Palak Paneer")) return "पालक पनीर";
        if (englishName.equals("Chicken Biryani")) return "चिकन बिरयानी";
        if (englishName.equals("Dal Makhani")) return "दाल मखनी";
        if (englishName.equals("Chana Masala")) return "छोले मसाला";
        if (englishName.equals("Malai Kofta")) return "मलाई कोफ्ता";
        if (englishName.equals("Rogan Josh")) return "रोगन जोश";
        
        if (englishName.equals("Butter Naan")) return "बटर नान";
        if (englishName.equals("Garlic Naan")) return "लसूण नान";
        if (englishName.equals("Tandoori Roti")) return "तंदूरी रोटी";
        
        if (englishName.equals("Gulab Jamun")) return "गुलाब जामुन";
        if (englishName.equals("Rasmalai")) return "रसमलाई";
        if (englishName.equals("Kulfi")) return "कुल्फी";
        if (englishName.equals("Jalebi")) return "जिलेबी";
        
        if (englishName.equals("Masala Chai")) return "मसाला चहा";
        if (englishName.equals("Lassi")) return "लस्सी";
        if (englishName.equals("Mango Shake")) return "आंबा शेक";
        if (englishName.equals("Fresh Lime Soda")) return "ताजे लिंबू सोडा";
        if (englishName.equals("Badam Milk")) return "बदाम दूध";
        
        // Common menu item name translations
        if (englishName.equals("Margherita Pizza")) return "मार्गरिटा पिझ्झा";
        if (englishName.equals("Caesar Salad")) return "सीझर सलाड";
        if (englishName.equals("Chocolate Cake")) return "चॉकलेट केक";
        if (englishName.equals("Cappuccino")) return "कॅपुचिनो";
        return englishName; // Default if no translation
    }
    
    private String getHindiName(String englishName) {
        // Indian food item name translations for Hindi
        if (englishName.equals("Masala Dosa")) return "मसाला डोसा";
        if (englishName.equals("Idli Sambar")) return "इडली सांभर";
        if (englishName.equals("Aloo Paratha")) return "आलू पराठा";
        if (englishName.equals("Poha")) return "पोहा";
        if (englishName.equals("Chole Bhature")) return "छोले भटूरे";
        
        if (englishName.equals("Paneer Tikka")) return "पनीर टिक्का";
        if (englishName.equals("Samosa")) return "समोसा";
        if (englishName.equals("Onion Bhaji")) return "प्याज़ पकोड़ा";
        if (englishName.equals("Paani Puri")) return "पानी पूरी";
        if (englishName.equals("Dahi Puri")) return "दही पूरी";
        
        if (englishName.equals("Butter Chicken")) return "बटर चिकन";
        if (englishName.equals("Palak Paneer")) return "पालक पनीर";
        if (englishName.equals("Chicken Biryani")) return "चिकन बिरयानी";
        if (englishName.equals("Dal Makhani")) return "दाल मखनी";
        if (englishName.equals("Chana Masala")) return "छोले मसाला";
        if (englishName.equals("Malai Kofta")) return "मलाई कोफ्ता";
        if (englishName.equals("Rogan Josh")) return "रोगन जोश";
        
        if (englishName.equals("Butter Naan")) return "बटर नान";
        if (englishName.equals("Garlic Naan")) return "लहसुन नान";
        if (englishName.equals("Tandoori Roti")) return "तंदूरी रोटी";
        
        if (englishName.equals("Gulab Jamun")) return "गुलाब जामुन";
        if (englishName.equals("Rasmalai")) return "रसमलाई";
        if (englishName.equals("Kulfi")) return "कुल्फी";
        if (englishName.equals("Jalebi")) return "जलेबी";
        
        if (englishName.equals("Masala Chai")) return "मसाला चाय";
        if (englishName.equals("Lassi")) return "लस्सी";
        if (englishName.equals("Mango Shake")) return "आम शेक";
        if (englishName.equals("Fresh Lime Soda")) return "ताजा नींबू सोडा";
        if (englishName.equals("Badam Milk")) return "बादाम दूध";
        
        // Common menu item name translations
        if (englishName.equals("Margherita Pizza")) return "मार्गरीटा पिज्जा";
        if (englishName.equals("Caesar Salad")) return "सीज़र सलाद";
        if (englishName.equals("Chocolate Cake")) return "चॉकलेट केक";
        if (englishName.equals("Cappuccino")) return "कैपुचिनो";
        return englishName; // Default if no translation
    }
    
    private String getSpanishDescription(String englishDescription) {
        // Common menu item description translations
        if (englishDescription.contains("Classic pizza with tomato sauce"))
            return "Pizza clásica con salsa de tomate, mozzarella y albahaca";
        if (englishDescription.contains("Fresh romaine lettuce"))
            return "Lechuga romana fresca con aderezo César, crutones y parmesano";
        if (englishDescription.contains("Rich chocolate cake"))
            return "Pastel de chocolate rico con cobertura de ganache";
        if (englishDescription.contains("Espresso with steamed milk"))
            return "Espresso con leche al vapor y espuma";
        return englishDescription; // Default if no translation
    }
    
    private String getFrenchDescription(String englishDescription) {
        // Common menu item description translations
        if (englishDescription.contains("Classic pizza with tomato sauce"))
            return "Pizza classique avec sauce tomate, mozzarella et basilic";
        if (englishDescription.contains("Fresh romaine lettuce"))
            return "Laitue romaine fraîche avec vinaigrette César, croûtons et parmesan";
        if (englishDescription.contains("Rich chocolate cake"))
            return "Gâteau au chocolat riche avec glaçage ganache";
        if (englishDescription.contains("Espresso with steamed milk"))
            return "Espresso avec lait chauffé à la vapeur et mousse";
        return englishDescription; // Default if no translation
    }
    
    private String getMarathiDescription(String englishDescription) {
        // Indian food item description translations
        if (englishDescription.contains("Crispy rice and lentil crepe filled with spiced potato"))
            return "मसालेदार बटाटा भरलेले कुरकुरीत तांदूळ आणि डाळीचे क्रेप, खोबरेल चटणी आणि सांबार सोबत सर्व्ह केले जाते";
        if (englishDescription.contains("Soft steamed rice cakes"))
            return "मऊ वाफेत शिजवलेले तांदूळ केक, डाळीच्या सूप आणि खोबरेल चटणीसह सर्व्ह केले जातात";
        if (englishDescription.contains("Whole wheat flatbread stuffed with spiced potato"))
            return "मसालेदार बटाट्याने भरलेली पूर्ण गव्हाची पोळी, दह्या आणि लोणच्यासह सर्व्ह केली जाते";
        if (englishDescription.contains("Flattened rice cooked with onions"))
            return "कांदा, वाटाणे आणि मसाल्यांसह शिजवलेले चपटे तांदूळ, ताज्या कोथिंबीर आणि लिंबाने सजवलेले";
        if (englishDescription.contains("Deep-fried bread served with spicy chickpea curry"))
            return "मसालेदार छोले करीसह सर्व्ह केलेली तळलेली भटुरी, लोणची वाटलेल्या कांद्यांसह आणि दह्यासह";
            
        if (englishDescription.contains("Cubes of cottage cheese marinated in yogurt"))
            return "दही आणि मसाल्यात मॅरिनेट केलेले पनीरचे क्यूब्स, तंदुरात भाजलेले";
        if (englishDescription.contains("Triangular pastry filled with spiced potatoes"))
            return "मसालेदार बटाटा आणि वाटाण्यांनी भरलेले त्रिकोणी पेस्ट्री, पुदिना आणि चिंचेच्या चटणीसह सर्व्ह केले जाते";
        if (englishDescription.contains("Crispy onion fritters"))
            return "बेसन आणि मसाल्यांनी बनवलेले कुरकुरीत कांदा भजी";
        if (englishDescription.contains("Hollow crispy puri filled with spiced water"))
            return "मसालेदार पाणी, चिंचेची चटणी आणि बटाट्याने भरलेले पोकळ कुरकुरीत पुरी";
        if (englishDescription.contains("Crispy puris topped with potatoes"))
            return "बटाटा, दही, चिंचेची चटणी आणि सेवने सजवलेले कुरकुरीत पुरी";
            
        if (englishDescription.contains("Tandoori chicken cooked in rich tomato"))
            return "तंदुरी चिकन टोमॅटो, लोणी आणि क्रीमच्या समृद्ध सॉसमध्ये शिजवले";
        if (englishDescription.contains("Cottage cheese cubes in a creamy spinach"))
            return "क्रीमयुक्त पालकाच्या ग्रेव्हीमध्ये पनीरचे क्यूब्स";
        if (englishDescription.contains("Fragrant rice layered with spiced chicken"))
            return "मसालेदार चिकनसह स्तरीय सुगंधी तांदूळ, दमावर शिजवलेले, रायत्यासह सर्व्ह केले जातात";
        if (englishDescription.contains("Black lentils and kidney beans slow-cooked"))
            return "काळी डाळ आणि राजमा लोणी आणि क्रीमसह हळू आचेवर शिजवले";
        if (englishDescription.contains("Chickpeas cooked in a spicy tomato-based gravy"))
            return "मसालेदार टोमॅटो-आधारित ग्रेव्हीमध्ये शिजवलेले छोले";
        if (englishDescription.contains("Deep-fried paneer balls in a rich and creamy tomato gravy"))
            return "समृद्ध आणि क्रीमयुक्त टोमॅटो ग्रेव्हीमध्ये तळलेले पनीरचे गोळे";
        if (englishDescription.contains("Aromatic Kashmiri lamb curry"))
            return "मसाल्यांच्या मिश्रणासह शिजवलेले सुगंधी काश्मिरी मटण करी";
            
        if (englishDescription.contains("Soft leavened flatbread brushed with butter"))
            return "लोण्याने ब्रश केलेले मऊ खमीर फ्लॅटब्रेड";
        if (englishDescription.contains("Soft flatbread topped with garlic and butter"))
            return "लसूण आणि लोण्यासह सर्व्ह केलेले मऊ फ्लॅटब्रेड";
        if (englishDescription.contains("Whole wheat flatbread baked in tandoor"))
            return "तंदुरात भाजलेले पूर्ण गव्हाचे फ्लॅटब्रेड";
            
        if (englishDescription.contains("Deep-fried milk solids soaked in sugar syrup"))
            return "साखरेच्या सिरपमध्ये भिजवलेले तळलेले दुधाचे घन, इलायची आणि गुलाब पाण्याने सुगंधित";
        if (englishDescription.contains("Soft cottage cheese dumplings soaked in sweetened"))
            return "गोड, दाट दुधात भिजवलेले मऊ पनीरचे डंपलिंग";
        if (englishDescription.contains("Traditional Indian ice cream"))
            return "वेलची, केशर आणि पिस्त्याने सुगंधित पारंपारिक भारतीय आईस्क्रीम";
        if (englishDescription.contains("Deep-fried batter soaked in sugar syrup"))
            return "साखरेच्या सिरपमध्ये भिजवलेले तळलेले बॅटर, गरम सर्व्ह केले जाते";
            
        if (englishDescription.contains("Spiced tea with ginger"))
            return "आले, वेलची, दालचिनी आणि दुधासह मसालेदार चहा";
        if (englishDescription.contains("Sweet or salty yogurt-based drink"))
            return "गोड किंवा खारट दही-आधारित पेय, फळे किंवा मसाल्यांनी चवदार";
        if (englishDescription.contains("Thick mango milkshake"))
            return "आईस्क्रीम आणि सुक्या फळांनी सजवलेला दाट आंबा मिल्कशेक";
        if (englishDescription.contains("Refreshing drink made with lime"))
            return "लिंबू, साखर, मीठ आणि सोडा वॉटरने बनवलेले ताजेतवाने पेय";
        if (englishDescription.contains("Milk flavored with almond paste"))
            return "बदाम पेस्ट, वेलची आणि केशरने सुगंधित दूध";
        
        // Common menu item description translations
        if (englishDescription.contains("Classic pizza with tomato sauce"))
            return "टोमॅटो सॉस, मोझरेला आणि तुळशीसह क्लासिक पिझ्झा";
        if (englishDescription.contains("Fresh romaine lettuce"))
            return "सीझर ड्रेसिंग, क्रूटन्स आणि पार्मेसनसह ताजी रोमेन लेट्यूस";
        if (englishDescription.contains("Rich chocolate cake"))
            return "गॅनाश फ्रॉस्टिंगसह रिच चॉकलेट केक";
        if (englishDescription.contains("Espresso with steamed milk"))
            return "स्टीम केलेले दूध आणि फोमसह एस्प्रेसो";
        return englishDescription; // Default if no translation
    }
    
    private String getHindiDescription(String englishDescription) {
        // Indian food item description translations
        if (englishDescription.contains("Crispy rice and lentil crepe filled with spiced potato"))
            return "मसालेदार आलू से भरी हुई कुरकुरी चावल और दाल की क्रेप, नारियल चटनी और सांभर के साथ परोसी जाती है";
        if (englishDescription.contains("Soft steamed rice cakes"))
            return "नरम भाप से पकाए हुए चावल केक, दाल के सूप और नारियल चटनी के साथ परोसे जाते हैं";
        if (englishDescription.contains("Whole wheat flatbread stuffed with spiced potato"))
            return "मसालेदार आलू से भरी हुई गेहूं की रोटी, दही और अचार के साथ परोसी जाती है";
        if (englishDescription.contains("Flattened rice cooked with onions"))
            return "प्याज, मटर और मसालों के साथ पकाया हुआ चपटा चावल, ताजा धनिया और नींबू से सजाया हुआ";
        if (englishDescription.contains("Deep-fried bread served with spicy chickpea curry"))
            return "मसालेदार छोले की सब्जी के साथ परोसी गई तली हुई भटूरी, अचार वाले प्याज और दही के साथ";
            
        if (englishDescription.contains("Cubes of cottage cheese marinated in yogurt"))
            return "दही और मसालों में मैरिनेटेड पनीर के टुकड़े, तंदूर में पकाए हुए";
        if (englishDescription.contains("Triangular pastry filled with spiced potatoes"))
            return "मसालेदार आलू और मटर से भरी त्रिकोणीय पेस्ट्री, पुदीना और इमली की चटनी के साथ परोसी जाती है";
        if (englishDescription.contains("Crispy onion fritters"))
            return "बेसन और मसालों से बने कुरकुरे प्याज के पकौड़े";
        if (englishDescription.contains("Hollow crispy puri filled with spiced water"))
            return "मसालेदार पानी, इमली की चटनी और आलू से भरी खोखली कुरकुरी पूरी";
        if (englishDescription.contains("Crispy puris topped with potatoes"))
            return "आलू, दही, इमली की चटनी और सेव से सजी कुरकुरी पूरियां";
            
        if (englishDescription.contains("Tandoori chicken cooked in rich tomato"))
            return "तंदूरी चिकन को टमाटर, मक्खन और क्रीम के रिच सॉस में पकाया गया";
        if (englishDescription.contains("Cottage cheese cubes in a creamy spinach"))
            return "क्रीमी पालक की ग्रेवी में पनीर के टुकड़े";
        if (englishDescription.contains("Fragrant rice layered with spiced chicken"))
            return "मसालेदार चिकन के साथ परतदार सुगंधित चावल, दम पर पकाए हुए, रायता के साथ परोसे जाते हैं";
        if (englishDescription.contains("Black lentils and kidney beans slow-cooked"))
            return "काली दाल और राजमा को मक्खन और क्रीम के साथ धीमी आंच पर पकाया गया";
        if (englishDescription.contains("Chickpeas cooked in a spicy tomato-based gravy"))
            return "मसालेदार टमाटर आधारित ग्रेवी में पकाए गए छोले";
        if (englishDescription.contains("Deep-fried paneer balls in a rich and creamy tomato gravy"))
            return "रिच और क्रीमी टमाटर ग्रेवी में तले हुए पनीर के बॉल्स";
        if (englishDescription.contains("Aromatic Kashmiri lamb curry"))
            return "मसालों के मिश्रण के साथ पकाई गई खुशबूदार कश्मीरी मटन करी";
            
        if (englishDescription.contains("Soft leavened flatbread brushed with butter"))
            return "मक्खन से ब्रश की हुई नरम खमीरी फ्लैटब्रेड";
        if (englishDescription.contains("Soft flatbread topped with garlic and butter"))
            return "लहसुन और मक्खन के साथ परोसी गई नरम फ्लैटब्रेड";
        if (englishDescription.contains("Whole wheat flatbread baked in tandoor"))
            return "तंदूर में पकाई गई गेहूं की फ्लैटब्रेड";
            
        if (englishDescription.contains("Deep-fried milk solids soaked in sugar syrup"))
            return "चीनी के सिरप में भिगोए हुए तले हुए दूध के ठोस, इलायची और गुलाब जल से सुगंधित";
        if (englishDescription.contains("Soft cottage cheese dumplings soaked in sweetened"))
            return "मीठे, गाढ़े दूध में भिगोए हुए नरम पनीर के डम्पलिंग";
        if (englishDescription.contains("Traditional Indian ice cream"))
            return "इलायची, केसर और पिस्ता से सुगंधित पारंपरिक भारतीय आइसक्रीम";
        if (englishDescription.contains("Deep-fried batter soaked in sugar syrup"))
            return "चीनी के सिरप में भिगोया हुआ तला हुआ बैटर, गरम परोसा जाता है";
            
        if (englishDescription.contains("Spiced tea with ginger"))
            return "अदरक, इलायची, दालचीनी और दूध के साथ मसालेदार चाय";
        if (englishDescription.contains("Sweet or salty yogurt-based drink"))
            return "मीठा या नमकीन दही आधारित पेय, फलों या मसालों से स्वादित";
        if (englishDescription.contains("Thick mango milkshake"))
            return "आइसक्रीम और सूखे मेवों से सजा मोटा आम मिल्कशेक";
        if (englishDescription.contains("Refreshing drink made with lime"))
            return "नींबू, चीनी, नमक और सोडा वाटर से बना ताज़गी भरा पेय";
        if (englishDescription.contains("Milk flavored with almond paste"))
            return "बादाम पेस्ट, इलायची और केसर से सुगंधित दूध";
        
        // Common menu item description translations
        if (englishDescription.contains("Classic pizza with tomato sauce"))
            return "टमाटर सॉस, मोज़ेरेला और तुलसी के साथ क्लासिक पिज्जा";
        if (englishDescription.contains("Fresh romaine lettuce"))
            return "सीज़र ड्रेसिंग, क्रूटन और पार्मेसन के साथ ताजा रोमेन लेटस";
        if (englishDescription.contains("Rich chocolate cake"))
            return "गनाश फ्रॉस्टिंग के साथ रिच चॉकलेट केक";
        if (englishDescription.contains("Espresso with steamed milk"))
            return "स्टीम किया हुआ दूध और फोम के साथ एस्प्रेसो";
        return englishDescription; // Default if no translation
    }
    
    private String getSpanishCategory(String englishCategory) {
        // Category translations
        if (englishCategory.equals("Main Course")) return "Plato Principal";
        if (englishCategory.equals("Starters")) return "Entrantes";
        if (englishCategory.equals("Starter")) return "Entrante";
        if (englishCategory.equals("Desserts")) return "Postres";
        if (englishCategory.equals("Dessert")) return "Postre";
        if (englishCategory.equals("Drinks")) return "Bebidas";
        if (englishCategory.equals("Breakfast")) return "Desayuno";
        if (englishCategory.equals("Breads")) return "Panes";
        if (englishCategory.equals("Snacks")) return "Aperitivos";
        return englishCategory; // Default if no translation
    }
    
    private String getFrenchCategory(String englishCategory) {
        // Category translations
        if (englishCategory.equals("Main Course")) return "Plat Principal";
        if (englishCategory.equals("Starters")) return "Entrées";
        if (englishCategory.equals("Starter")) return "Entrée";
        if (englishCategory.equals("Desserts")) return "Desserts";
        if (englishCategory.equals("Dessert")) return "Dessert";
        if (englishCategory.equals("Drinks")) return "Boissons";
        if (englishCategory.equals("Breakfast")) return "Petit Déjeuner";
        if (englishCategory.equals("Breads")) return "Pains";
        if (englishCategory.equals("Snacks")) return "Encas";
        return englishCategory; // Default if no translation
    }
    
    private String getMarathiCategory(String englishCategory) {
        // Category translations
        if (englishCategory.equals("Main Course")) return "मुख्य पदार्थ";
        if (englishCategory.equals("Starters")) return "स्टार्टर्स";
        if (englishCategory.equals("Starter")) return "स्टार्टर";
        if (englishCategory.equals("Desserts")) return "डेझर्ट्स";
        if (englishCategory.equals("Dessert")) return "डेझर्ट";
        if (englishCategory.equals("Drinks")) return "पेय";
        if (englishCategory.equals("Breakfast")) return "नाश्ता";
        if (englishCategory.equals("Breads")) return "पोळी/नान";
        if (englishCategory.equals("Snacks")) return "नाश्ते";
        return englishCategory; // Default if no translation
    }
    
    private String getHindiCategory(String englishCategory) {
        // Category translations
        if (englishCategory.equals("Main Course")) return "मुख्य भोजन";
        if (englishCategory.equals("Starters")) return "स्टार्टर्स";
        if (englishCategory.equals("Starter")) return "स्टार्टर";
        if (englishCategory.equals("Desserts")) return "मिठाई";
        if (englishCategory.equals("Dessert")) return "मिठाई";
        if (englishCategory.equals("Drinks")) return "पेय";
        if (englishCategory.equals("Breakfast")) return "नाश्ता";
        if (englishCategory.equals("Breads")) return "रोटी/नान";
        if (englishCategory.equals("Snacks")) return "स्नैक्स";
        return englishCategory; // Default if no translation
    }
    
    public String getNameEn() {
        return nameEn;
    }
    
    public String getDescriptionEn() {
        return descriptionEn;
    }
    
    public String getCategoryEn() {
        return categoryEn;
    }
} 