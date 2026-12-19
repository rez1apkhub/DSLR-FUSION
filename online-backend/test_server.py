import base64, io, json, os, unittest
from unittest.mock import patch
from PIL import Image
import server

def image(fmt):
    b=io.BytesIO();Image.new("RGB",(1600,900),(100,140,180)).save(b,fmt);return b.getvalue()

def request(fields=None, token="private-token-at-least-24-characters", path="/edit",method="POST"):
    content, body=server.encode_request(fields or {"prompt":"Portrait","quality":"xhigh","detail":"maximum","mode":"master"},image("JPEG"))
    # encode_request is for upstream image[]; Android contract uses image field
    body=body.replace(b'name="image[]"',b'name="image"')
    env={"REQUEST_METHOD":method,"PATH_INFO":path,"CONTENT_TYPE":content,
         "CONTENT_LENGTH":str(len(body)),"wsgi.input":io.BytesIO(body),"HTTP_AUTHORIZATION":"Bearer "+token}
    result=[]
    data=b"".join(server.app(env,lambda status,headers:result.append((status,dict(headers)))))
    return result[0][0],result[0][1],data

class TestGateway(unittest.TestCase):
    def setUp(self):
        self.env=patch.dict(os.environ,{"FUSION_ACCESS_TOKEN":"private-token-at-least-24-characters","OPENAI_API_KEY":"mock-key","FUSION_EDITS_PER_HOUR":"2"})
        self.env.start();server._times.clear()
    def tearDown(self):
        self.env.stop()
    def test_sizes(self):
        self.assertEqual(server.native_size(1920,1080),(3840,2160))
        self.assertEqual(server.native_size(1080,1920),(2160,3840))
        self.assertEqual(server.native_size(1000,1000),(2880,2880))
        for w,h in [(4000,3000),(3000,4000),(9,20),(3,1),(1,3),(37,19)]:
            for level in ("balanced","maximum"):
                x,y=server.native_size(w,h,level)
                self.assertTrue(x%16==0 and y%16==0 and max(x,y)<=3840)
                self.assertTrue(655360<=x*y<=8294400 and max(x,y)<=3*min(x,y))
                self.assertLess(abs(x/y-w/h),.04)
        with self.assertRaises(server.Problem):server.native_size(1,4)
    def test_auth(self):
        with patch.object(server,"call_provider") as provider:
            self.assertTrue(request(token="wrong")[0].startswith("401"))
            provider.assert_not_called()
    def test_health(self):
        self.assertEqual(request(path="/healthz",method="GET")[0],"200 OK")
    def test_bad_params(self):
        with patch.object(server,"call_provider") as provider:
            self.assertTrue(request({"prompt":"x","quality":"ultra"})[0].startswith("400"))
            provider.assert_not_called()
    def test_forward_and_limit(self):
        png=image("PNG")
        with patch.object(server,"call_provider",return_value=png) as provider:
            status,headers,data=request()
            self.assertEqual(status,"200 OK");self.assertEqual(headers["Content-Type"],"image/png")
            self.assertEqual(data,png)
            self.assertEqual(provider.call_args.args[1:5],("Portrait","xhigh","maximum","master"))
            self.assertEqual(request()[0],"200 OK")
            self.assertTrue(request()[0].startswith("429"))
            self.assertEqual(provider.call_count,2)
    def test_real_request_shape_mocked(self):
        class Mock:
            def __enter__(self):return self
            def __exit__(self,*args): pass
            def read(self,n):return json.dumps({"data":[{"b64_json":base64.b64encode(image("PNG")).decode()}]}).encode()
        with patch("urllib.request.urlopen",return_value=Mock()) as urlopen:
            data=server.call_provider(image("JPEG"),"Portrait","xhigh","maximum","master","dummy")
            req=urlopen.call_args.args[0]
            self.assertEqual(req.full_url,server.API_URL)
            for field in [b'gpt-image-2.6-sunburst',b'3840x2160',b'xhigh',b'name="image[]"',b'Portrait']:
                self.assertIn(field,req.data)
            self.assertTrue(data.startswith(b"\x89PNG"))
if __name__=="__main__":unittest.main()
