package com.paintplanner.app.presentation.dashboard;

import androidx.lifecycle.ViewModel;

import com.paintplanner.app.data.model.RoomDetailsRequest;

import java.util.HashMap;
import java.util.Map;

public class SharedInspectionViewModel extends ViewModel {
    // 1. Questionnaire Data
    private com.paintplanner.app.data.model.InspectionQuestionnaireRequest questionnaireData;
    private String lastStep = null;

    // --- lastStep ---
    public void setLastStep(String step) {
        this.lastStep = step;
    }
    public String getLastStep() {
        return lastStep;
    }

    // 2. Inspection Images (Local Paths)
    private final Map<String, String> imagePaths = new HashMap<>();

    // 3. BHK Type
    private String bhkType;

    // 4. Room details Map
    private final Map<String, com.paintplanner.app.data.model.RoomDetailsRequest> roomDataMap = new HashMap<>();

    // 4.1 Room Configuration List
    private final java.util.List<String> roomConfigList = new java.util.ArrayList<>();

    // 5. Addons
    private Map<String, Object> addonRequest = null;

    // --- Room Config ---
    public void setRoomConfigList(java.util.List<String> list) {
        roomConfigList.clear();
        if (list != null) roomConfigList.addAll(list);
    }
    public java.util.List<String> getRoomConfigList() {
        return roomConfigList;
    }

    // 6. Quotation Photos
    private final Map<String, android.graphics.Bitmap> quotationPhotos = new java.util.HashMap<>();

    // 7. Paint Rates
    private final java.util.Map<String, Double> paintRates = new java.util.HashMap<>();

    // 8. Masking Price
    private double maskingPrice = 0.0;

    // --- Questionnaire ---
    public void setQuestionnaireData(com.paintplanner.app.data.model.InspectionQuestionnaireRequest data) {
        this.questionnaireData = data;
    }
    public com.paintplanner.app.data.model.InspectionQuestionnaireRequest getQuestionnaireData() {
        return questionnaireData;
    }

    // --- Images ---
    public void saveImagePath(String key, String path) {
        imagePaths.put(key, path);
    }
    public Map<String, String> getImagePaths() {
        return imagePaths;
    }

    // --- BHK Type ---
    public void setBhkType(String type) {
        this.bhkType = type;
    }
    public String getBhkType() {
        return bhkType;
    }

    // --- Rooms ---
    public void saveRoomData(String roomName, com.paintplanner.app.data.model.RoomDetailsRequest data) {
        roomDataMap.put(roomName, data);
    }
    public com.paintplanner.app.data.model.RoomDetailsRequest getRoomData(String roomName) {
        return roomDataMap.get(roomName);
    }
    public Map<String, com.paintplanner.app.data.model.RoomDetailsRequest> getAllRoomData() {
        return roomDataMap;
    }

    // --- Addons ---
    public void saveAddonData(Map<String, Object> data) {
        this.addonRequest = data;
    }
    public Map<String, Object> getAddonData() {
        return addonRequest;
    }

    // --- Quotation Photos ---
    public void saveQuotationPhoto(String key, android.graphics.Bitmap bitmap) {
        quotationPhotos.put(key, bitmap);
    }
    public Map<String, android.graphics.Bitmap> getQuotationPhotos() {
        return quotationPhotos;
    }

    // --- Paint Rates ---
    public void setPaintRates(java.util.Map<String, Double> rates) {
        this.paintRates.clear();
        this.paintRates.putAll(rates);
    }
    public double getRate(String paintType) {
        if (paintType == null) return 0;
        Double rate = paintRates.get(paintType);
        return rate != null ? rate : 0;
    }
    public java.util.Map<String, Double> getPaintRates() {
        return paintRates;
    }

    // --- Masking Price ---
    public void setMaskingPrice(double price) {
        this.maskingPrice = price;
    }
    public double getMaskingPrice() {
        return maskingPrice;
    }

    public void clearData() {
        if (questionnaireData != null) questionnaireData = null;
        lastStep = null;
        imagePaths.clear();
        bhkType = null;
        roomDataMap.clear();
        roomConfigList.clear();
        if (addonRequest != null) addonRequest = null;
        quotationPhotos.clear();
        paintRates.clear();
        maskingPrice = 0.0;
    }

    // --- Persistence ---
    public void persistToLocal(android.content.Context context, String enquiryId) {
        if (enquiryId == null || enquiryId.isEmpty()) return;
        android.content.SharedPreferences prefs = context.getSharedPreferences("inspection_local_storage", android.content.Context.MODE_PRIVATE);
        android.content.SharedPreferences.Editor editor = prefs.edit();
        
        com.google.gson.Gson gson = new com.google.gson.Gson();
        
        if (questionnaireData != null) {
            editor.putString("questionnaire_" + enquiryId, gson.toJson(questionnaireData));
        }
        
        if (!imagePaths.isEmpty()) {
            editor.putString("images_" + enquiryId, gson.toJson(imagePaths));
        }
        
        if (bhkType != null) {
            editor.putString("bhk_" + enquiryId, bhkType);
        }
        
        if (!roomDataMap.isEmpty()) {
            editor.putString("rooms_" + enquiryId, gson.toJson(roomDataMap));
        }

        if (!roomConfigList.isEmpty()) {
            editor.putString("config_" + enquiryId, gson.toJson(roomConfigList));
        }
        
        if (addonRequest != null) {
            editor.putString("addons_" + enquiryId, gson.toJson(addonRequest));
        }

        if (lastStep != null) {
            editor.putString("last_step_" + enquiryId, lastStep);
        }
        
        editor.putLong("masking_" + enquiryId, Double.doubleToRawLongBits(maskingPrice));
        editor.putBoolean("has_data_" + enquiryId, true);
        editor.apply();
    }

    public boolean loadFromLocal(android.content.Context context, String enquiryId) {
        if (enquiryId == null || enquiryId.isEmpty()) return false;
        android.content.SharedPreferences prefs = context.getSharedPreferences("inspection_local_storage", android.content.Context.MODE_PRIVATE);
        if (!prefs.getBoolean("has_data_" + enquiryId, false)) return false;
        
        com.google.gson.Gson gson = new com.google.gson.Gson();
        
        String qJson = prefs.getString("questionnaire_" + enquiryId, null);
        if (qJson != null) {
            questionnaireData = gson.fromJson(qJson, com.paintplanner.app.data.model.InspectionQuestionnaireRequest.class);
        }
        
        String iJson = prefs.getString("images_" + enquiryId, null);
        if (iJson != null) {
            java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<Map<String, String>>(){}.getType();
            Map<String, String> paths = gson.fromJson(iJson, type);
            if (paths != null) {
                imagePaths.clear();
                imagePaths.putAll(paths);
            }
        }
        
        bhkType = prefs.getString("bhk_" + enquiryId, null);
        
        String rJson = prefs.getString("rooms_" + enquiryId, null);
        if (rJson != null) {
            java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<Map<String, RoomDetailsRequest>>(){}.getType();
            Map<String, RoomDetailsRequest> rooms = gson.fromJson(rJson, type);
            if (rooms != null) {
                roomDataMap.clear();
                roomDataMap.putAll(rooms);
            }
        }

        String cJson = prefs.getString("config_" + enquiryId, null);
        if (cJson != null) {
            java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<java.util.List<String>>(){}.getType();
            java.util.List<String> config = gson.fromJson(cJson, type);
            if (config != null) {
                roomConfigList.clear();
                roomConfigList.addAll(config);
            }
        }
        
        String aJson = prefs.getString("addons_" + enquiryId, null);
        if (aJson != null) {
            java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<Map<String, Object>>(){}.getType();
            addonRequest = gson.fromJson(aJson, type);
        }

        lastStep = prefs.getString("last_step_" + enquiryId, null);
        
        long mBits = prefs.getLong("masking_" + enquiryId, 0);
        maskingPrice = Double.longBitsToDouble(mBits);
        
        return true;
    }

    public static boolean hasLocalData(android.content.Context context, String enquiryId) {
        if (enquiryId == null || enquiryId.isEmpty()) return false;
        android.content.SharedPreferences prefs = context.getSharedPreferences("inspection_local_storage", android.content.Context.MODE_PRIVATE);
        return prefs.getBoolean("has_data_" + enquiryId, false);
    }
    
    public void clearLocalData(android.content.Context context, String enquiryId) {
        if (enquiryId == null || enquiryId.isEmpty()) return;
        android.content.SharedPreferences prefs = context.getSharedPreferences("inspection_local_storage", android.content.Context.MODE_PRIVATE);
        prefs.edit()
            .remove("questionnaire_" + enquiryId)
            .remove("images_" + enquiryId)
            .remove("bhk_" + enquiryId)
            .remove("rooms_" + enquiryId)
            .remove("addons_" + enquiryId)
            .remove("masking_" + enquiryId)
            .remove("has_data_" + enquiryId)
            .apply();
    }
}
