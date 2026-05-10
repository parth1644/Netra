import cv2
from ultralytics import YOLO
import math
from config import CONFIDENCE_THRESHOLD, MODEL_NAME

model = YOLO(MODEL_NAME)

def detect(frame):
    results = model(frame, verbose=False)
    detections = []
    
    for result in results:
        for box in result.boxes:
            conf = float(box.conf[0])
            if conf >= CONFIDENCE_THRESHOLD:
                cls_id = int(box.cls[0])
                label = model.names[cls_id]
                
                # Mock distance calculation based on bounding box height
                x1, y1, x2, y2 = box.xyxy[0].tolist()
                box_height = y2 - y1
                distance_metres = round(max(0.5, 500 / max(1, box_height)), 1)
                distance_footsteps = int(math.ceil(distance_metres * 2))
                
                spoken_text = f"{label.capitalize()} ahead, {distance_footsteps} footsteps away"
                
                detections.append({
                    "label": label,
                    "confidence": round(conf, 2),
                    "distance_metres": distance_metres,
                    "distance_footsteps": distance_footsteps,
                    "priority": "high",
                    "spoken_text": spoken_text
                })
                
    # Sort by distance (closest first)
    detections.sort(key=lambda x: x['distance_metres'])
    
    return detections
