package com.example.hotelmanagement.firebase;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.hotelmanagement.models.AttendanceModel;
import com.example.hotelmanagement.models.LeaveRequestModel;
import com.example.hotelmanagement.models.PayrollModel;
import com.example.hotelmanagement.models.StaffModel;
import com.example.hotelmanagement.models.NoticeModel;
import com.example.hotelmanagement.models.LeaveApplication;
import com.example.hotelmanagement.models.WorkAllocationModel;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Helper class for Firebase operations related to staff management
 */
public class StaffFirebaseHelper {
    private static final String TAG = "StaffFirebaseHelper";
    
    // Firebase nodes
    private static final String STAFF_NODE = "staff";
    private static final String ATTENDANCE_NODE = "attendance";
    private static final String LEAVE_REQUESTS_NODE = "leave_requests";
    private static final String PAYROLL_NODE = "payroll";
    private static final String NOTICE_NODE = "notices";
    
    private final DatabaseReference databaseRef;
    private final CollectionReference attendance;
    private final Context context;

    // Collection paths
    private static final String STAFF_COLLECTION = "staff";
    private static final String LEAVE_COLLECTION = "leave_applications";
    private static final String WORK_ALLOCATION_COLLECTION = "work_allocation";
    private static final String ATTENDANCE_COLLECTION = "attendance";
    private static final String PAYROLL_COLLECTION = "payroll";
    private static final String STAFF_PHOTOS_COLLECTION = "staff_photos";
    
    public interface FirebaseCallback<T> {
        void onSuccess(T result);
        void onError(Exception exception);
    }
    
    // Constructor
    public StaffFirebaseHelper(Context context) {
        this.context = context;
        this.databaseRef = FirebaseDatabase.getInstance().getReference();
        // Initialize Firestore references
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        attendance = firestore.collection(ATTENDANCE_NODE);
    }
    
    /*==================================*
     * STAFF OPERATIONS
     *==================================*/
    
    /**
     * Add a new staff member
     *
     * @param staff The staff object to add
     * @param callback Callback for success/error
     */
    public void addStaff(StaffModel staff, FirebaseCallback<String> callback) {
        String staffId = staff.getId();
        if (staffId == null || staffId.isEmpty()) {
            staffId = UUID.randomUUID().toString();
            staff.setId(staffId);
        }

        // Create a final copy of staffId to use in the lambda
        final String finalStaffId = staffId;

        DatabaseReference staffRef = databaseRef.child(STAFF_COLLECTION).child(staffId);
        
        // Convert to Map for Firebase
        Map<String, Object> staffMap = new HashMap<>();
        staffMap.put("id", staff.getId());
        staffMap.put("name", staff.getName());
        staffMap.put("email", staff.getEmail());
        staffMap.put("position", staff.getPosition());
        staffMap.put("contact", staff.getContact());
        staffMap.put("role", staff.getRole());
        staffMap.put("department", staff.getDepartment());
        staffMap.put("joinDate", staff.getJoinDate());
        staffMap.put("salary", staff.getSalary());
        staffMap.put("shiftStart", staff.getShiftStart());
        staffMap.put("shiftEnd", staff.getShiftEnd());
        staffMap.put("address", staff.getAddress());
        staffMap.put("remainingLeaves", staff.getRemainingLeaves());
        staffMap.put("isActive", staff.isActive());

        staffRef.setValue(staffMap)
                .addOnSuccessListener(aVoid -> callback.onSuccess(finalStaffId))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error adding staff: " + e.getMessage());
                    callback.onError(e);
                });
    }
    
    /**
     * Get a list of all staff members
     *
     * @param callback Callback for success/error
     */
    public void getAllStaff(FirebaseCallback<List<StaffModel>> callback) {
        databaseRef.child(STAFF_COLLECTION).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<StaffModel> staffList = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        StaffModel staff = new StaffModel(
                                snapshot.child("id").getValue(String.class),
                                snapshot.child("name").getValue(String.class),
                                snapshot.child("email").getValue(String.class),
                                snapshot.child("position").getValue(String.class),
                                snapshot.child("contact").getValue(String.class),
                                snapshot.child("role").getValue(String.class),
                                snapshot.child("department").getValue(String.class),
                                snapshot.child("joinDate").getValue(String.class),
                                snapshot.child("salary").getValue(Double.class),
                                snapshot.child("shiftStart").getValue(String.class),
                                snapshot.child("shiftEnd").getValue(String.class),
                                snapshot.child("address").getValue(String.class),
                                snapshot.child("remainingLeaves").getValue(Integer.class),
                                snapshot.child("isActive").getValue(Boolean.class)
                        );
                        staffList.add(staff);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing staff: " + e.getMessage());
                    }
                }
                callback.onSuccess(staffList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error getting staff: " + error.getMessage());
                callback.onError(new Exception(error.getMessage()));
            }
        });
    }
    
    /**
     * Get a specific staff member by ID
     *
     * @param staffId The ID of the staff member
     * @param callback Callback for success/error
     */
    public void getStaffById(String staffId, FirebaseCallback<StaffModel> callback) {
        databaseRef.child(STAFF_COLLECTION).child(staffId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                StaffModel staff = dataSnapshot.getValue(StaffModel.class);
                if (staff != null) {
                    staff.setId(dataSnapshot.getKey());
                    callback.onSuccess(staff);
                } else {
                    callback.onError(new Exception("Staff not found"));
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get staff", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Update staff information
     *
     * @param staff The updated staff object
     * @param callback Callback for success/error
     */
    public void updateStaff(StaffModel staff, FirebaseCallback<Boolean> callback) {
        Map<String, Object> staffValues = staff.toMap();
        
        databaseRef.child(STAFF_COLLECTION).child(staff.getId()).updateChildren(staffValues)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Staff updated successfully: " + staff.getId());
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating staff", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Delete a staff member
     *
     * @param staffId The ID of the staff member to delete
     * @param callback Callback for success/error
     */
    public void deleteStaff(String staffId, FirebaseCallback<Boolean> callback) {
        databaseRef.child(STAFF_COLLECTION).child(staffId).removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Staff deleted successfully: " + staffId);
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting staff", e);
                    callback.onError(e);
                });
    }
    
    /*==================================*
     * ATTENDANCE OPERATIONS
     *==================================*/
    
    /**
     * Mark attendance for a staff member
     *
     * @param staffId The ID of the staff member
     * @param staffName The name of the staff member
     * @param status The status of the attendance (e.g., PRESENT, ABSENT)
     * @param checkInTime The check-in time
     * @param checkOutTime The check-out time
     * @param onSuccessListener Callback for success
     * @param onFailureListener Callback for error
     */
    public void markAttendance(String staffId, String staffName, String status, 
                              String checkInTime, String checkOutTime, 
                              OnSuccessListener<Void> onSuccessListener,
                              OnFailureListener onFailureListener) {
        if (staffId == null || staffId.isEmpty()) {
            if (onFailureListener != null) {
                onFailureListener.onFailure(new Exception("Invalid staff ID"));
            }
            return;
        }

        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        final AttendanceModel attendanceModel = new AttendanceModel();
        attendanceModel.setStaffId(staffId);
        attendanceModel.setStaffName(staffName);
        attendanceModel.setDate(date);
        attendanceModel.setStatus(status);
        attendanceModel.setCheckInTime(checkInTime);
        attendanceModel.setCheckOutTime(checkOutTime);

        // First, check if an attendance record already exists for this staff on this date
        attendance.whereEqualTo("staffId", staffId)
                .whereEqualTo("date", date)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        // Update existing record
                        DocumentSnapshot documentSnapshot = queryDocumentSnapshots.getDocuments().get(0);
                        final String attendanceId = documentSnapshot.getId();
                        
                        attendance.document(attendanceId)
                                .set(attendanceModel)
                                .addOnSuccessListener(aVoid -> {
                                    if (onSuccessListener != null) {
                                        onSuccessListener.onSuccess(aVoid);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (onFailureListener != null) {
                                        onFailureListener.onFailure(e);
                                    }
                                });
                    } else {
                        // Create new record
                        final String newAttendanceId = attendance.document().getId();
                        attendanceModel.setId(newAttendanceId);
                        
                        attendance.document(newAttendanceId)
                                .set(attendanceModel)
                                .addOnSuccessListener(aVoid -> {
                                    if (onSuccessListener != null) {
                                        onSuccessListener.onSuccess(aVoid);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (onFailureListener != null) {
                                        onFailureListener.onFailure(e);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    if (onFailureListener != null) {
                        onFailureListener.onFailure(e);
                    }
                });
    }
    
    /**
     * Update attendance record (e.g., check-out time)
     *
     * @param attendance The updated attendance object
     * @param callback Callback for success/error
     */
    public void updateAttendance(AttendanceModel attendance, FirebaseCallback<Boolean> callback) {
        Map<String, Object> attendanceValues = attendance.toMap();
        
        databaseRef.child(ATTENDANCE_NODE).child(attendance.getId()).updateChildren(attendanceValues)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Attendance updated successfully: " + attendance.getId());
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating attendance", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Get attendance records for a specific staff member
     *
     * @param staffId The ID of the staff member
     * @param callback Callback for success/error
     */
    public void getStaffAttendance(String staffId, FirebaseCallback<List<AttendanceModel>> callback) {
        Query query = databaseRef.child(ATTENDANCE_NODE).orderByChild("staffId").equalTo(staffId);
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<AttendanceModel> attendanceList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    AttendanceModel attendance = snapshot.getValue(AttendanceModel.class);
                    if (attendance != null) {
                        attendance.setId(snapshot.getKey());
                        attendanceList.add(attendance);
                    }
                }
                
                callback.onSuccess(attendanceList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get attendance", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Get attendance records for a specific date
     *
     * @param date The date in YYYY-MM-DD format
     * @param callback Callback for success/error
     */
    public void getAttendanceByDate(String date, FirebaseCallback<List<AttendanceModel>> callback) {
        Query query = databaseRef.child(ATTENDANCE_NODE).orderByChild("date").equalTo(date);
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<AttendanceModel> attendanceList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    AttendanceModel attendance = snapshot.getValue(AttendanceModel.class);
                    if (attendance != null) {
                        attendance.setId(snapshot.getKey());
                        attendanceList.add(attendance);
                    }
                }
                
                callback.onSuccess(attendanceList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get attendance by date", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Get all attendance records
     *
     * @param callback Callback for success/error
     */
    public void getAttendanceRecords(FirebaseCallback<List<AttendanceModel>> callback) {
        attendance.get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<AttendanceModel> attendanceList = new ArrayList<>();
                    for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                        AttendanceModel attendance = document.toObject(AttendanceModel.class);
                        if (attendance != null) {
                            attendance.setId(document.getId());
                            attendanceList.add(attendance);
                        }
                    }
                    callback.onSuccess(attendanceList);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting attendance records", e);
                    callback.onError(e);
                });
    }
    
    /*==================================*
     * LEAVE REQUEST OPERATIONS
     *==================================*/
    
    /**
     * Submit a leave request
     *
     * @param leaveRequest The leave request object
     * @param callback Callback for success/error
     */
    public void submitLeaveRequest(LeaveRequestModel leaveRequest, FirebaseCallback<String> callback) {
        String leaveId = databaseRef.child(LEAVE_REQUESTS_NODE).push().getKey();
        leaveRequest.setId(leaveId);
        
        databaseRef.child(LEAVE_REQUESTS_NODE).child(leaveId).setValue(leaveRequest.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Leave request submitted successfully with ID: " + leaveId);
                    callback.onSuccess(leaveId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error submitting leave request", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Get all leave requests
     *
     * @param callback Callback for success/error
     */
    public void getAllLeaveRequests(FirebaseCallback<List<LeaveRequestModel>> callback) {
        databaseRef.child(LEAVE_REQUESTS_NODE).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<LeaveRequestModel> leaveList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    LeaveRequestModel leave = snapshot.getValue(LeaveRequestModel.class);
                    if (leave != null) {
                        leave.setId(snapshot.getKey());
                        leaveList.add(leave);
                    }
                }
                
                callback.onSuccess(leaveList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get leave requests", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Get leave requests for a specific staff member
     *
     * @param staffId The ID of the staff member
     * @param callback Callback for success/error
     */
    public void getStaffLeaveRequests(String staffId, FirebaseCallback<List<LeaveRequestModel>> callback) {
        Query query = databaseRef.child(LEAVE_REQUESTS_NODE).orderByChild("staffId").equalTo(staffId);
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<LeaveRequestModel> leaveList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    LeaveRequestModel leave = snapshot.getValue(LeaveRequestModel.class);
                    if (leave != null) {
                        leave.setId(snapshot.getKey());
                        leaveList.add(leave);
                    }
                }
                
                callback.onSuccess(leaveList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get staff leave requests", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Update leave request status (Approve/Reject)
     *
     * @param leaveId The ID of the leave request
     * @param status The new status (APPROVED, REJECTED)
     * @param reviewedBy The ID of the manager who reviewed
     * @param reviewedByName The name of the manager who reviewed
     * @param reviewNotes Notes from the manager
     * @param callback Callback for success/error
     */
    public void updateLeaveStatus(String leaveId, String status, String reviewedBy, 
                                String reviewedByName, String reviewNotes, 
                                FirebaseCallback<Boolean> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        updates.put("reviewedBy", reviewedBy);
        updates.put("reviewedByName", reviewedByName);
        updates.put("reviewNotes", reviewNotes);
        updates.put("reviewTimestamp", System.currentTimeMillis());
        
        databaseRef.child(LEAVE_REQUESTS_NODE).child(leaveId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Leave request status updated to " + status);
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating leave status", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Get pending leave requests
     *
     * @param callback Callback for success/error
     */
    public void getPendingLeaveRequests(FirebaseCallback<List<LeaveRequestModel>> callback) {
        Query query = databaseRef.child(LEAVE_REQUESTS_NODE).orderByChild("status").equalTo("PENDING");
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<LeaveRequestModel> leaveList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    LeaveRequestModel leave = snapshot.getValue(LeaveRequestModel.class);
                    if (leave != null) {
                        leave.setId(snapshot.getKey());
                        leaveList.add(leave);
                    }
                }
                
                callback.onSuccess(leaveList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get pending leave requests", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Get leave requests for a specific staff member
     *
     * @param staffId The ID of the staff member
     * @param callback Callback for success/error
     */
    public void getLeaveRequestsByStaffId(String staffId, FirebaseCallback<List<LeaveRequestModel>> callback) {
        Query query = databaseRef.child(LEAVE_REQUESTS_NODE).orderByChild("staffId").equalTo(staffId);
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<LeaveRequestModel> leaveList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    LeaveRequestModel leave = snapshot.getValue(LeaveRequestModel.class);
                    if (leave != null) {
                        leave.setId(snapshot.getKey());
                        leaveList.add(leave);
                    }
                }
                
                callback.onSuccess(leaveList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get staff leave requests", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /*==================================*
     * PAYROLL OPERATIONS
     *==================================*/
    
    /**
     * Create a payroll record
     *
     * @param payroll The payroll object
     * @param callback Callback for success/error
     */
    public void createPayroll(PayrollModel payroll, FirebaseCallback<String> callback) {
        String payrollId = databaseRef.child(PAYROLL_NODE).push().getKey();
        payroll.setId(payrollId);
        
        databaseRef.child(PAYROLL_NODE).child(payrollId).setValue(payroll.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Payroll created successfully with ID: " + payrollId);
                    callback.onSuccess(payrollId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating payroll", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Get all payroll records
     *
     * @param callback Callback for success/error
     */
    public void getAllPayrolls(FirebaseCallback<List<PayrollModel>> callback) {
        databaseRef.child(PAYROLL_NODE).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<PayrollModel> payrollList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    PayrollModel payroll = snapshot.getValue(PayrollModel.class);
                    if (payroll != null) {
                        payroll.setId(snapshot.getKey());
                        payrollList.add(payroll);
                    }
                }
                
                callback.onSuccess(payrollList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get payroll records", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Get payroll records for a specific staff member
     *
     * @param staffId The ID of the staff member
     * @param callback Callback for success/error
     */
    public void getStaffPayrolls(String staffId, FirebaseCallback<List<PayrollModel>> callback) {
        Query query = databaseRef.child(PAYROLL_NODE).orderByChild("staffId").equalTo(staffId);
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<PayrollModel> payrollList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    PayrollModel payroll = snapshot.getValue(PayrollModel.class);
                    if (payroll != null) {
                        payroll.setId(snapshot.getKey());
                        payrollList.add(payroll);
                    }
                }
                
                callback.onSuccess(payrollList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get staff payroll records", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Update payroll status (e.g., mark as paid)
     *
     * @param payrollId The ID of the payroll record
     * @param paymentStatus The new status (PAID, CANCELLED)
     * @param paymentMethod The payment method
     * @param paymentDate The payment date
     * @param paymentReference The payment reference
     * @param notes Payment notes
     * @param callback Callback for success/error
     */
    public void updatePayrollStatus(String payrollId, String paymentStatus, String paymentMethod,
                                  String paymentDate, String paymentReference, String notes,
                                  FirebaseCallback<Boolean> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("paymentStatus", paymentStatus);
        updates.put("paymentMethod", paymentMethod);
        updates.put("paymentDate", paymentDate);
        updates.put("paymentReference", paymentReference);
        updates.put("notes", notes);
        updates.put("paidTimestamp", System.currentTimeMillis());
        
        databaseRef.child(PAYROLL_NODE).child(payrollId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Payroll status updated to " + paymentStatus);
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating payroll status", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Get payroll records for a specific month
     *
     * @param month The month in YYYY-MM format
     * @param callback Callback for success/error
     */
    public void getPayrollsByMonth(String month, FirebaseCallback<List<PayrollModel>> callback) {
        Query query = databaseRef.child(PAYROLL_NODE).orderByChild("month").equalTo(month);
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<PayrollModel> payrollList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    PayrollModel payroll = snapshot.getValue(PayrollModel.class);
                    if (payroll != null) {
                        payroll.setId(snapshot.getKey());
                        payrollList.add(payroll);
                    }
                }
                
                callback.onSuccess(payrollList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get payroll records by month", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Update a payroll record
     *
     * @param payroll The updated payroll object
     * @param callback Callback for success/error
     */
    public void updatePayroll(PayrollModel payroll, FirebaseCallback<Boolean> callback) {
        Map<String, Object> payrollValues = payroll.toMap();
        
        databaseRef.child(PAYROLL_NODE).child(payroll.getId()).updateChildren(payrollValues)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Payroll updated successfully: " + payroll.getId());
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating payroll", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Updates the status of a leave request (approve/reject)
     * @param leaveRequest The leave request to update
     * @param callback Callback with success or error
     */
    public void updateLeaveRequestStatus(LeaveRequestModel leaveRequest, FirebaseCallback<Boolean> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", leaveRequest.getStatus());
        
        databaseRef.child(LEAVE_REQUESTS_NODE)
                .child(leaveRequest.getId())
                .updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess(true))
                .addOnFailureListener(callback::onError);
    }
    
    /*==================================*
     * NOTICE OPERATIONS
     *==================================*/
    
    /**
     * Post a new notice
     *
     * @param notice The notice object
     * @param callback Callback for success/error
     */
    public void postNotice(NoticeModel notice, FirebaseCallback<String> callback) {
        String noticeId = databaseRef.child(NOTICE_NODE).push().getKey();
        notice.setId(noticeId);
        
        databaseRef.child(NOTICE_NODE).child(noticeId).setValue(notice.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Notice posted successfully with ID: " + noticeId);
                    callback.onSuccess(noticeId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error posting notice", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Get all active notices
     *
     * @param callback Callback for success/error
     */
    public void getActiveNotices(FirebaseCallback<List<NoticeModel>> callback) {
        Query query = databaseRef.child(NOTICE_NODE).orderByChild("isActive").equalTo(true);
        
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<NoticeModel> noticeList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    NoticeModel notice = snapshot.getValue(NoticeModel.class);
                    if (notice != null) {
                        notice.setId(snapshot.getKey());
                        noticeList.add(notice);
                    }
                }
                
                // Sort by timestamp (newest first)
                Collections.sort(noticeList, (n1, n2) -> Long.compare(n2.getTimestamp(), n1.getTimestamp()));
                
                callback.onSuccess(noticeList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get notices", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Get all notices (active and inactive)
     *
     * @param callback Callback for success/error
     */
    public void getAllNotices(FirebaseCallback<List<NoticeModel>> callback) {
        databaseRef.child(NOTICE_NODE).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<NoticeModel> noticeList = new ArrayList<>();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    NoticeModel notice = snapshot.getValue(NoticeModel.class);
                    if (notice != null) {
                        notice.setId(snapshot.getKey());
                        noticeList.add(notice);
                    }
                }
                
                // Sort by timestamp (newest first)
                Collections.sort(noticeList, (n1, n2) -> Long.compare(n2.getTimestamp(), n1.getTimestamp()));
                
                callback.onSuccess(noticeList);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to get notices", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Update a notice's active status
     *
     * @param noticeId The ID of the notice
     * @param isActive New active status
     * @param callback Callback for success/error
     */
    public void updateNoticeStatus(String noticeId, boolean isActive, FirebaseCallback<Boolean> callback) {
        databaseRef.child(NOTICE_NODE).child(noticeId).child("isActive").setValue(isActive)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Notice status updated to " + isActive);
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating notice status", e);
                    callback.onError(e);
                });
    }
    
    /**
     * Delete a notice
     *
     * @param noticeId The ID of the notice to delete
     * @param callback Callback for success/error
     */
    public void deleteNotice(String noticeId, FirebaseCallback<Boolean> callback) {
        databaseRef.child(NOTICE_NODE).child(noticeId).removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Notice deleted successfully");
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting notice", e);
                    callback.onError(e);
                });
    }

    /**
     * Save staff profile photo as Base64 string
     * @param staffId Staff ID
     * @param imageUri Image URI
     * @param callback Callback to handle the result
     */
    public void saveStaffPhoto(String staffId, Uri imageUri, FirebaseCallback<String> callback) {
        if (imageUri == null) {
            callback.onError(new IllegalArgumentException("Image URI is null"));
            return;
        }

        try {
            // Convert image to Base64
            android.content.ContentResolver resolver = context.getContentResolver();
            java.io.InputStream inputStream = resolver.openInputStream(imageUri);
            byte[] bytes = new byte[inputStream.available()];
            inputStream.read(bytes);
            inputStream.close();
            String base64Image = android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT);

            // Save to Firebase
            databaseRef.child(STAFF_PHOTOS_COLLECTION).child(staffId).setValue(base64Image)
                    .addOnSuccessListener(aVoid -> callback.onSuccess(staffId))
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error saving staff photo: " + e.getMessage());
                        callback.onError(e);
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error processing image: " + e.getMessage());
            callback.onError(e);
        }
    }

    /**
     * Submit a leave application
     * @param staffId Staff ID
     * @param startDate Start date of leave
     * @param endDate End date of leave
     * @param leaveType Type of leave
     * @param reason Reason for leave
     * @param callback Callback to handle the result
     */
    public void submitLeaveApplication(String staffId, String startDate, String endDate, 
                               String leaveType, String reason, FirebaseCallback<String> callback) {
        String leaveId = UUID.randomUUID().toString();
        
        Map<String, Object> leaveApp = new HashMap<>();
        leaveApp.put("id", leaveId);
        leaveApp.put("staffId", staffId);
        leaveApp.put("startDate", startDate);
        leaveApp.put("endDate", endDate);
        leaveApp.put("leaveType", leaveType);
        leaveApp.put("reason", reason);
        leaveApp.put("status", "PENDING");
        leaveApp.put("appliedDate", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        
        databaseRef.child(LEAVE_COLLECTION).child(leaveId).setValue(leaveApp)
                .addOnSuccessListener(aVoid -> callback.onSuccess(leaveId))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error submitting leave application: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Update leave status
     * @param leaveId Leave application ID
     * @param status New status
     * @param comments Approver comments
     * @param callback Callback to handle the result
     */
    public void updateLeaveStatus(String leaveId, String status, String comments, 
                               FirebaseCallback<Void> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        updates.put("approverComments", comments);
        
        databaseRef.child(LEAVE_COLLECTION).child(leaveId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating leave status: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Get pending leave applications
     * @param callback Callback to handle the result
     */
    public void getPendingLeaveApplications(FirebaseCallback<List<LeaveApplication>> callback) {
        databaseRef.child(LEAVE_COLLECTION)
                .orderByChild("status")
                .equalTo("PENDING")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        List<LeaveApplication> applications = new ArrayList<>();
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            try {
                                LeaveApplication application = new LeaveApplication();
                                application.setId(snapshot.child("id").getValue(String.class));
                                application.setStaffId(snapshot.child("staffId").getValue(String.class));
                                application.setStartDateString(snapshot.child("startDate").getValue(String.class));
                                application.setEndDateString(snapshot.child("endDate").getValue(String.class));
                                application.setLeaveType(snapshot.child("leaveType").getValue(String.class));
                                application.setReason(snapshot.child("reason").getValue(String.class));
                                application.setStatus(snapshot.child("status").getValue(String.class));
                                application.setAppliedDateString(snapshot.child("appliedDate").getValue(String.class));
                                application.setApproverComments(snapshot.child("approverComments").getValue(String.class));
                                applications.add(application);
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing leave application: " + e.getMessage());
                            }
                        }
                        callback.onSuccess(applications);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Error getting leave applications: " + error.getMessage());
                        callback.onError(new Exception(error.getMessage()));
                    }
                });
    }

    /**
     * Get leave applications by staff ID
     * @param staffId Staff ID
     * @param callback Callback to handle the result
     */
    public void getLeaveApplicationsByStaff(String staffId, FirebaseCallback<List<LeaveApplication>> callback) {
        databaseRef.child(LEAVE_COLLECTION)
                .orderByChild("staffId")
                .equalTo(staffId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        List<LeaveApplication> applications = new ArrayList<>();
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            try {
                                LeaveApplication application = new LeaveApplication();
                                application.setId(snapshot.child("id").getValue(String.class));
                                application.setStaffId(snapshot.child("staffId").getValue(String.class));
                                application.setStartDateString(snapshot.child("startDate").getValue(String.class));
                                application.setEndDateString(snapshot.child("endDate").getValue(String.class));
                                application.setLeaveType(snapshot.child("leaveType").getValue(String.class));
                                application.setReason(snapshot.child("reason").getValue(String.class));
                                application.setStatus(snapshot.child("status").getValue(String.class));
                                application.setAppliedDateString(snapshot.child("appliedDate").getValue(String.class));
                                application.setApproverComments(snapshot.child("approverComments").getValue(String.class));
                                applications.add(application);
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing leave application: " + e.getMessage());
                            }
                        }
                        callback.onSuccess(applications);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Error getting leave applications: " + error.getMessage());
                        callback.onError(new Exception(error.getMessage()));
                    }
                });
    }

    /**
     * Mark attendance for a staff member
     * @param staffId Staff ID
     * @param date Date string (yyyy-MM-dd)
     * @param status Attendance status (e.g., "Present", "Absent", "Late")
     * @param checkIn Check-in time
     * @param checkOut Check-out time
     * @param callback Callback to handle the result
     */
    public void markAttendance(String staffId, String date, String status, 
                             String checkIn, String checkOut, FirebaseCallback<Void> callback) {
        String attendanceId = staffId + "_" + date;
        
        Map<String, Object> attendance = new HashMap<>();
        attendance.put("staffId", staffId);
        attendance.put("date", date);
        attendance.put("status", status);
        attendance.put("checkIn", checkIn);
        attendance.put("checkOut", checkOut);
        
        databaseRef.child(ATTENDANCE_COLLECTION).child(attendanceId).setValue(attendance)
                .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error marking attendance: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Add a work allocation record
     * @param staffId Staff ID
     * @param task Task description
     * @param date Due date
     * @param status Task status
     * @param callback Callback to handle the result
     */
    public void addWorkAllocation(String staffId, String task, String date, 
                               String status, FirebaseCallback<String> callback) {
        String workId = UUID.randomUUID().toString();
        
        Map<String, Object> work = new HashMap<>();
        work.put("id", workId);
        work.put("staffId", staffId);
        work.put("task", task);
        work.put("date", date);
        work.put("status", status);
        
        databaseRef.child(WORK_ALLOCATION_COLLECTION).child(workId).setValue(work)
                .addOnSuccessListener(aVoid -> callback.onSuccess(workId))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error adding work allocation: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Add a payroll record
     * @param staffId Staff ID
     * @param staffName Staff name
     * @param month Month (e.g., "January 2023")
     * @param baseSalary Base salary
     * @param deductions Deductions
     * @param netSalary Net salary
     * @param callback Callback to handle the result
     */
    public void addPayrollRecord(String staffId, String staffName, String month, 
                              double baseSalary, double deductions, double netSalary, 
                              FirebaseCallback<String> callback) {
        String payrollId = staffId + "_" + month.replace(" ", "_");
        
        Map<String, Object> payroll = new HashMap<>();
        payroll.put("id", payrollId);
        payroll.put("staffId", staffId);
        payroll.put("staffName", staffName);
        payroll.put("month", month);
        payroll.put("baseSalary", baseSalary);
        payroll.put("deductions", deductions);
        payroll.put("netSalary", netSalary);
        payroll.put("paymentDate", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        payroll.put("status", "PENDING");
        
        databaseRef.child(PAYROLL_COLLECTION).child(payrollId).setValue(payroll)
                .addOnSuccessListener(aVoid -> callback.onSuccess(payrollId))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error adding payroll record: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Get all work allocations
     * 
     * @param callback Callback to handle the result
     */
    public void getAllWorkAllocations(FirebaseCallback<List<WorkAllocationModel>> callback) {
        databaseRef.child(WORK_ALLOCATION_COLLECTION).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                List<WorkAllocationModel> workList = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        WorkAllocationModel work = snapshot.getValue(WorkAllocationModel.class);
                        if (work != null) {
                            work.setId(snapshot.getKey());
                            workList.add(work);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing work allocation data", e);
                    }
                }
                callback.onSuccess(workList);
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Failed to get work allocations", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }

    /**
     * Get work allocations for a specific staff member
     * 
     * @param staffId Staff ID to get allocations for
     * @param callback Callback to handle the result
     */
    public void getWorkAllocationsByStaffId(String staffId, FirebaseCallback<List<WorkAllocationModel>> callback) {
        Query query = databaseRef.child(WORK_ALLOCATION_COLLECTION).orderByChild("staffId").equalTo(staffId);
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                List<WorkAllocationModel> workList = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        WorkAllocationModel work = snapshot.getValue(WorkAllocationModel.class);
                        if (work != null) {
                            work.setId(snapshot.getKey());
                            workList.add(work);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing work allocation data", e);
                    }
                }
                callback.onSuccess(workList);
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Failed to get work allocations for staff", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }

    /**
     * Update work allocation status
     * 
     * @param workId Work allocation ID
     * @param status New status (ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED)
     * @param callback Callback to handle the result
     */
    public void updateWorkAllocationStatus(String workId, String status, FirebaseCallback<Boolean> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        
        if (status.equals("COMPLETED")) {
            updates.put("completionTimestamp", System.currentTimeMillis());
        }
        
        databaseRef.child(WORK_ALLOCATION_COLLECTION).child(workId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Work allocation status updated to " + status);
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating work allocation status", e);
                    callback.onError(e);
                });
    }

    /**
     * Delete staff members with specific names 
     * (for removing problematic staff entries)
     * 
     * @param callback Callback for success/error
     */
    public void deleteProblematicStaffByName(final FirebaseCallback<Integer> callback) {
        databaseRef.child(STAFF_COLLECTION).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int count = 0;
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        String name = snapshot.child("name").getValue(String.class);
                        String id = snapshot.child("id").getValue(String.class);
                        
                        // Check for problematic staff names
                        if (name != null && 
                            (name.toLowerCase().contains("rushii") || 
                             name.toLowerCase().contains("neel") || 
                             name.toLowerCase().contains("shubham"))) {
                            
                            // Delete this staff node directly
                            snapshot.getRef().removeValue();
                            count++;
                            Log.d(TAG, "Deleted problematic staff from Firebase: " + name);
                        }
                        
                        // Also check for null or empty IDs
                        if (id == null || id.isEmpty()) {
                            snapshot.getRef().removeValue();
                            count++;
                            Log.d(TAG, "Deleted staff with invalid ID from Firebase: " + name);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing staff record: " + e.getMessage());
                    }
                }
                
                callback.onSuccess(count);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to query staff", databaseError.toException());
                callback.onError(databaseError.toException());
            }
        });
    }
} 