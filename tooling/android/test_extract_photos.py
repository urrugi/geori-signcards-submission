import unittest
from PIL import Image
from extract_photos import extract_cell
class PhotoTests(unittest.TestCase):
 def test_cell_order_and_bounds(self):
  sheet=Image.new("RGB",(303,202))
  for y in range(2):
   for x in range(3): sheet.paste((x*60,y*120,0),(x*101,y*101,(x+1)*101,(y+1)*101))
  for i in range(6):
   cell=extract_cell(sheet,{"columns":3,"rows":2,"cellIndex":i,"sourceWidth":303,"sourceHeight":202})
   self.assertEqual((101,101),cell.size); self.assertEqual((i%3*60,i//3*120,0),cell.getpixel((50,50)))
 def test_invalid_cell_is_rejected(self):
  with self.assertRaises(ValueError): extract_cell(Image.new("RGB",(300,200)),{"columns":3,"rows":2,"cellIndex":6,"sourceWidth":300,"sourceHeight":200})
 def test_source_size_must_match_manifest(self):
  with self.assertRaises(ValueError): extract_cell(Image.new("RGB",(300,200)),{"columns":3,"rows":2,"cellIndex":0,"sourceWidth":301,"sourceHeight":200})
if __name__=="__main__": unittest.main()
