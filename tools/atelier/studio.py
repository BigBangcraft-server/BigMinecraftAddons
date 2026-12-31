"""Orthographic two-view CPU renderer with depth buffer and separate outer layer."""
import numpy as np
from functools import lru_cache
from PIL import Image
from atelier import boxes,faces

@lru_cache(None)
def geometry(slim,back,villager=False):
    w,h=160,256
    a=3 if slim else 4
    at=dict(head=(0,4),body=(0,14),ra=(-4-a/2,14),la=(4+a/2,14),rl=(-2,26),ll=(2,26))
    theta=np.radians(156 if back else -24)
    el=np.radians(11)
    cs,sn,ce,se=np.cos(theta),np.sin(theta),np.cos(el),np.sin(el)
    mat=np.array([[cs,0,-sn],[se*sn,ce,se*cs],[ce*sn,-se,ce*cs]])
    yy,xx=np.mgrid[0:h,0:w]
    xy=np.array([(xx+.5-w/2)/7,(yy+.5-h/2)/7]).reshape(2,-1)
    out=[]
    parts=boxes(slim)
    if villager:
        parts={'head':(32,0,8,10,8,32,0),'body':(0,38,8,20,6,0,38)}
        at={'head':(0,5),'body':(0,20)}
        if villager=='Mercador':
            parts.update(face=(0,0,8,10,8,0,0),feet=(0,22,4,12,4,0,22),boot=(0,22,4,12,4,0,22))
            at.update(face=(0,5),feet=(-2,28),boot=(2,28))
            parts.update(nose=(24,0,2,4,2,24,0),hands=(40,38,8,4,4,40,38),
                         sleeve=(44,22,4,8,4,44,22),other=(44,22,4,8,4,44,22))
            at.update(nose=(0,8),hands=(0,16),sleeve=(-5.8,14),other=(5.8,14))
    for part,box in parts.items():
        for layer in ([False] if villager else [False,True]):
            cx,cy=at[part]
            center=np.array([cx,cy-16,{'nose':5,'hands':5,'sleeve':2,'other':2}.get(part,0.)])
            dx,dy,dz=np.array(box[2:5])/2+layer*(.5 if part=='head' else .25)
            if part=="face": dx,dy,dz=3.95,4.95,3.95
            for face,(u,v,xs,ys) in faces(box,layer).items():
                origin,right,down,brightness={
                    'front':((-dx,-dy,dz),(2*dx,0,0),(0,2*dy,0),1.0),
                    'back':((dx,-dy,-dz),(-2*dx,0,0),(0,2*dy,0),1.0),
                    'left':((dx,-dy,dz),(0,0,-2*dz),(0,2*dy,0),.78),
                    'right':((-dx,-dy,-dz),(0,0,2*dz),(0,2*dy,0),.78),
                    'top':((-dx,-dy,-dz),(2*dx,0,0),(0,0,2*dz),1.08),
                    'bottom':((-dx,dy,dz),(2*dx,0,0),(0,0,-2*dz),.65)
                }[face]
                o=mat@(center+origin)
                basis=mat@np.array([right,down]).T
                if np.linalg.det(basis[:2])<=0:continue
                uv=np.linalg.inv(basis[:2])@(xy-o[:2,None])
                idx=np.where(((uv>=0)&(uv<1)).all(axis=0))[0]
                x,y=uv[:,idx]
                depth=o[2]+basis[2]@uv[:,idx]
                out.append((idx,v+(y*ys).astype(int),u+(x*xs).astype(int),brightness,depth))
    return out

def preview(image,slim,villager=False):
    tex=np.asarray(image)
    views=[]
    for back in (False,True):
        buf=np.zeros((256*160,4),np.uint8)
        depth=np.full(len(buf),-100.)
        for idx,y,x,b,z in geometry(slim,back,villager):
            col=tex[y,x]
            selected=(col[:,3]>0)&(depth[idx]<z)
            col[:,:3]=np.minimum(255,col[:,:3]*b)
            buf[idx[selected]]=col[selected]
            depth[idx[selected]]=z[selected]
        views.append(buf.reshape(256,160,4))
    return Image.fromarray(np.concatenate(views,axis=1))
