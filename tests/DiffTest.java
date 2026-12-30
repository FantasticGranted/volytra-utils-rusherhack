
import java.util.*;

/** Differential test: original Volytra Utils math vs RusherHack port, same inputs. */
public class DiffTest {
    static int checks = 0, fails = 0;
    static Random rnd = new Random(1234);
    static double d(double lo, double hi) { return lo + rnd.nextDouble() * (hi - lo); }
    static void eq(String what, Object a, Object b) {
        checks++;
        boolean same;
        if (a instanceof Double x && b instanceof Double y) same = (x.equals(y)) || (Double.isNaN(x) && Double.isNaN(y));
        else same = Objects.equals(String.valueOf(a), String.valueOf(b));
        if (!same) { fails++; if (fails < 20) System.out.println("MISMATCH " + what + ": orig=" + a + " port=" + b); }
    }
    static String s(Object o) { return String.valueOf(o); }

    public static void main(String[] args) {
        // AccelFlight
        for (int trial = 0; trial < 200; trial++) {
            var oc = new com.volytrautils.util.AccelFlight.Config(d(0,2), d(1,6), d(0.5,5), d(0.01,1), d(0,2), d(1,6), d(0.5,5), d(0.01,1), rnd.nextBoolean());
            var pc = new com.volytrautils.rusher.util.AccelFlight.Config(oc.startHorizontal(), oc.maxHorizontal(), oc.plateauHorizontal(), oc.stepHorizontal(), oc.startVertical(), oc.maxVertical(), oc.plateauVertical(), oc.stepVertical(), oc.accelerateUpward());
            var oa = new com.volytrautils.util.AccelFlight();
            var pa = new com.volytrautils.rusher.util.AccelFlight();
            oa.reset(oc); pa.reset(pc);
            for (int t = 0; t < 80; t++) {
                boolean moving = rnd.nextDouble() > 0.15;
                int sign = rnd.nextInt(3) - 1;
                oa.tickHorizontal(moving, oc); pa.tickHorizontal(moving, pc);
                oa.tickVertical(sign, oc); pa.tickVertical(sign, pc);
                eq("accel.h", oa.horizontal(), pa.horizontal());
                eq("accel.v", oa.vertical(), pa.vertical());
                eq("accel.atMax", oa.atMaxHorizontal(), pa.atMaxHorizontal());
                double req = d(-1, 5);
                eq("accel.capH", oa.capHorizontal(req), pa.capHorizontal(req));
                double rv = d(-5,5); eq("accel.capV", oa.capVertical(rv), pa.capVertical(rv));
                double vx = d(-4,4), vz = d(-4,4);
                double[] os = oa.scaleHorizontal(vx, vz), ps = pa.scaleHorizontal(vx, vz);
                eq("accel.scale0", os[0], ps[0]); eq("accel.scale1", os[1], ps[1]);
            }
        }
        for (int i = 0; i < 2000; i++) {
            double cur = d(0, 6), step = d(0, 1), pl = d(0, 5), cap = d(0, 6), floor = d(0, 2);
            int ticks = rnd.nextInt(20);
            eq("nextSpeed", com.volytrautils.util.AccelFlight.nextSpeedFor(cur, step, pl, cap), com.volytrautils.rusher.util.AccelFlight.nextSpeedFor(cur, step, pl, cap));
            eq("rewind", com.volytrautils.util.AccelFlight.rewindSpeedFor(cur, step, pl, floor, ticks), com.volytrautils.rusher.util.AccelFlight.rewindSpeedFor(cur, step, pl, floor, ticks));
        }
        // LanceMovementMath
        for (int i = 0; i < 5000; i++) {
            double dx=d(-5,5), dy=d(-5,5), dz=d(-5,5), mh=d(0.1,4), mv=d(0.1,4);
            eq("approach", s(com.volytrautils.modules.combat.LanceMovementMath.approachStep(dx,dy,dz,mh,mv)), s(com.volytrautils.rusher.modules.combat.LanceMovementMath.approachStep(dx,dy,dz,mh,mv)));
            eq("capScale", com.volytrautils.modules.combat.LanceMovementMath.capScale(dx,dy,dz,mh,mv), com.volytrautils.rusher.modules.combat.LanceMovementMath.capScale(dx,dy,dz,mh,mv));
            
        }
        rnd = new Random(99);
        for (int i = 0; i < 5000; i++) {
            double rx=d(-3,3), ry=d(-3,3), rz=d(-3,3), dx=d(-5,5), dy=d(-5,5), dz=d(-5,5), leash=d(0,3);
            eq("follow", com.volytrautils.modules.combat.LanceMovementMath.followFraction(rx,ry,rz,dx,dy,dz,leash), com.volytrautils.rusher.modules.combat.LanceMovementMath.followFraction(rx,ry,rz,dx,dy,dz,leash));
            
        }
        rnd = new Random(7);
        for (int i = 0; i < 3000; i++) {
            double prev=d(-4,1), g=d(0,0.1);
            eq("recovery", com.volytrautils.modules.combat.LanceMovementMath.nextRecoveryVelocity(prev, g), com.volytrautils.rusher.modules.combat.LanceMovementMath.nextRecoveryVelocity(prev, g));
            int age=rnd.nextInt(30), ping=rnd.nextInt(20);
            eq("strikeAge", com.volytrautils.modules.combat.LanceMovementMath.plausibleStrikeAge(age, ping), com.volytrautils.rusher.modules.combat.LanceMovementMath.plausibleStrikeAge(age, ping));
            int now=rnd.nextInt(100), last=rnd.nextInt(100), per=rnd.nextInt(15);
            boolean cr=rnd.nextBoolean();
            eq("webTiming", com.volytrautils.modules.combat.LanceWebTiming.canStart(now,last,per,cr), com.volytrautils.rusher.modules.combat.LanceWebTiming.canStart(now,last,per,cr));
        }
        // LanceAttackMath
        for (int i = 0; i < 3000; i++) {
            double x=d(-10,10), y=d(0,100), z=d(-10,10);
            var ob = new com.volytrautils.modules.combat.LanceAttackMath.Bounds(x-0.3,y,z-0.3,x+0.3,y+1.8,z+0.3);
            var pb = new com.volytrautils.rusher.modules.combat.LanceAttackMath.Bounds(x-0.3,y,z-0.3,x+0.3,y+1.8,z+0.3);
            double sg=d(0.1,3), dip=d(0,2), rg=d(0.5,6);
            var ol = com.volytrautils.modules.combat.LanceAttackMath.vertical(ob, sg, dip, rg);
            var pl2 = com.volytrautils.rusher.modules.combat.LanceAttackMath.vertical(pb, sg, dip, rg);
            eq("vertical", s(ol), s(pl2));
            double ax=d(-1,1), az=d(-1,1);
            var oh = com.volytrautils.modules.combat.LanceAttackMath.horizontal(ob, ax, az, sg, dip, rg);
            var ph = com.volytrautils.rusher.modules.combat.LanceAttackMath.horizontal(pb, ax, az, sg, dip, rg);
            eq("horizontal", s(oh), s(ph));
            var of = new com.volytrautils.modules.combat.LanceAttackMath.Point(d(-10,10), d(0,100), d(-10,10));
            var pf = new com.volytrautils.rusher.modules.combat.LanceAttackMath.Point(of.x(), of.y(), of.z());
            var ov = new com.volytrautils.modules.combat.LanceAttackMath.Point(d(-1,1), d(-1,1), d(-1,1));
            var pv = new com.volytrautils.rusher.modules.combat.LanceAttackMath.Point(ov.x(), ov.y(), ov.z());
            double mh=d(0.5,4), mv=d(0.5,4);
            eq("readyV", com.volytrautils.modules.combat.LanceAttackMath.readyToStrike(ol, of, ov, dip, mh, mv), com.volytrautils.rusher.modules.combat.LanceAttackMath.readyToStrike(pl2, pf, pv, dip, mh, mv));
            eq("readyH", com.volytrautils.modules.combat.LanceAttackMath.readyToStrike(oh, of, ov, dip, mh, mv), com.volytrautils.rusher.modules.combat.LanceAttackMath.readyToStrike(ph, pf, pv, dip, mh, mv));
        }
        // MaceMovementMath
        for (int i = 0; i < 3000; i++) {
            double a=d(-50,300), b=d(-5,5), c=d(-50,300);
            eq("mace.offset", com.volytrautils.util.MaceMovementMath.offsetAfterMove(a,b,c), com.volytrautils.rusher.util.MaceMovementMath.offsetAfterMove(a,b,c));
            boolean dive=rnd.nextBoolean();
            eq("mace.ghost", com.volytrautils.util.MaceMovementMath.ghostY(dive,a,c,b), com.volytrautils.rusher.util.MaceMovementMath.ghostY(dive,a,c,b));
            eq("mace.sweep", s(com.volytrautils.util.MaceMovementMath.sweptBody(a,b,c,c,a,b,0.3,1.8)), s(com.volytrautils.rusher.util.MaceMovementMath.sweptBody(a,b,c,c,a,b,0.3,1.8)));
        }
        // LancePathSafety
        for (int i = 0; i < 2000; i++) {
            double x=d(-5,5), y=d(-5,5), z=d(-5,5);
            var os = new com.volytrautils.modules.combat.LancePathSafety.Bounds(x,y,z,x+0.6,y+1.8,z+0.6);
            var ps = new com.volytrautils.rusher.modules.combat.LancePathSafety.Bounds(x,y,z,x+0.6,y+1.8,z+0.6);
            List<com.volytrautils.modules.combat.LancePathSafety.Bounds> oo = new ArrayList<>();
            List<com.volytrautils.rusher.modules.combat.LancePathSafety.Bounds> po = new ArrayList<>();
            for (int k = 0; k < 4; k++) {
                double ox=d(-6,6), oy=d(-6,6), oz=d(-6,6), w=d(0.2,2);
                oo.add(new com.volytrautils.modules.combat.LancePathSafety.Bounds(ox,oy,oz,ox+w,oy+w,oz+w));
                po.add(new com.volytrautils.rusher.modules.combat.LancePathSafety.Bounds(ox,oy,oz,ox+w,oy+w,oz+w));
            }
            double dx=d(-4,4), dy=d(-4,4), dz=d(-4,4);
            eq("swept", s(com.volytrautils.modules.combat.LancePathSafety.swept(os,dx,dy,dz)), s(com.volytrautils.rusher.modules.combat.LancePathSafety.swept(ps,dx,dy,dz)));
            eq("safeFraction", com.volytrautils.modules.combat.LancePathSafety.safeFraction(os,dx,dy,dz,oo), com.volytrautils.rusher.modules.combat.LancePathSafety.safeFraction(ps,dx,dy,dz,po));
            eq("detour", s(com.volytrautils.modules.combat.LancePathSafety.detour(os,dx,dy,dz,oo)), s(com.volytrautils.rusher.modules.combat.LancePathSafety.detour(ps,dx,dy,dz,po)));
            boolean st=rnd.nextBoolean();
            eq("allowDetour", com.volytrautils.modules.combat.LancePathSafety.allowDetour(st,dy), com.volytrautils.rusher.modules.combat.LancePathSafety.allowDetour(st,dy));
        }
        // LanceCrystalSafety
        for (int i = 0; i < 2000; i++) {
            var of = new com.volytrautils.modules.combat.LanceCrystalSafety.Point(d(-5,5), d(0,20), d(-5,5));
            var ot = new com.volytrautils.modules.combat.LanceCrystalSafety.Point(d(-5,5), d(0,20), d(-5,5));
            var pf = new com.volytrautils.rusher.modules.combat.LanceCrystalSafety.Point(of.x(), of.y(), of.z());
            var pt = new com.volytrautils.rusher.modules.combat.LanceCrystalSafety.Point(ot.x(), ot.y(), ot.z());
            List<com.volytrautils.modules.combat.LanceCrystalSafety.Point> oe = new ArrayList<>();
            List<com.volytrautils.rusher.modules.combat.LanceCrystalSafety.Point> pe = new ArrayList<>();
            for (int k = 0; k < 3; k++) {
                double x=d(-8,8), y=d(0,20), z=d(-8,8);
                oe.add(new com.volytrautils.modules.combat.LanceCrystalSafety.Point(x,y,z));
                pe.add(new com.volytrautils.rusher.modules.combat.LanceCrystalSafety.Point(x,y,z));
            }
            double th = d(1, 20);
            com.volytrautils.modules.combat.LanceCrystalSafety.DamageModel om = new com.volytrautils.modules.combat.LanceCrystalSafety.DamageModel() {
                public double reduce(double raw) { return raw * 0.4; }
                public double exact(com.volytrautils.modules.combat.LanceCrystalSafety.Point g, com.volytrautils.modules.combat.LanceCrystalSafety.Point s) { return Math.max(0, 20 - Math.hypot(g.x()-s.x(), g.z()-s.z()) * 2); }
            };
            com.volytrautils.rusher.modules.combat.LanceCrystalSafety.DamageModel pm = new com.volytrautils.rusher.modules.combat.LanceCrystalSafety.DamageModel() {
                public double reduce(double raw) { return raw * 0.4; }
                public double exact(com.volytrautils.rusher.modules.combat.LanceCrystalSafety.Point g, com.volytrautils.rusher.modules.combat.LanceCrystalSafety.Point s) { return Math.max(0, 20 - Math.hypot(g.x()-s.x(), g.z()-s.z()) * 2); }
            };
            eq("crystal.segment", s(com.volytrautils.modules.combat.LanceCrystalSafety.estimateSegment(of, ot, oe, th, om)), s(com.volytrautils.rusher.modules.combat.LanceCrystalSafety.estimateSegment(pf, pt, pe, th, pm)));
            double dist=d(0,14), ex=d(0,1), reach=d(1,6);
            eq("crystal.raw", com.volytrautils.modules.combat.LanceCrystalSafety.rawDamage(dist, ex), com.volytrautils.rusher.modules.combat.LanceCrystalSafety.rawDamage(dist, ex));
            eq("crystal.place", com.volytrautils.modules.combat.LanceCrystalSafety.canPlaceAt(of, ot, reach), com.volytrautils.rusher.modules.combat.LanceCrystalSafety.canPlaceAt(pf, pt, reach));
        }

        // LanceWebMath
        rnd = new Random(4242);
        java.util.function.Predicate<com.volytrautils.util.LanceWebMath.Cell> osup = c -> ((c.x() * 7 + c.y() * 13 + c.z() * 3) & 3) != 0;
        java.util.function.Predicate<com.volytrautils.rusher.util.LanceWebMath.Cell> psup = c -> ((c.x() * 7 + c.y() * 13 + c.z() * 3) & 3) != 0;
        java.util.function.Predicate<com.volytrautils.util.LanceWebMath.Cell> oweb = c -> ((c.x() * 5 + c.y() * 11 + c.z() * 17) % 5 + 5) % 5 < 2;
        java.util.function.Predicate<com.volytrautils.rusher.util.LanceWebMath.Cell> pweb = c -> ((c.x() * 5 + c.y() * 11 + c.z() * 17) % 5 + 5) % 5 < 2;
        for (int i = 0; i < 4000; i++) {
            int cx = rnd.nextInt(21) - 10, cy = rnd.nextInt(21) - 10, cz = rnd.nextInt(21) - 10;
            double ex = d(-10,10), ey = d(-10,10), ez = d(-10,10), reach = d(0.5, 7);
            boolean air = rnd.nextBoolean();
            eq("web.placement", s(com.volytrautils.util.LanceWebMath.placementClick(new com.volytrautils.util.LanceWebMath.Cell(cx,cy,cz), ex, ey, ez, reach, air, osup)),
                s(com.volytrautils.rusher.util.LanceWebMath.placementClick(new com.volytrautils.rusher.util.LanceWebMath.Cell(cx,cy,cz), ex, ey, ez, reach, air, psup)));
            double x = d(-5,5), y = d(-5,5), z = d(-5,5);
            var ob = new com.volytrautils.util.LanceWebMath.Bounds(x-0.3, y, z-0.3, x+0.3, y+1.8, z+0.3);
            var pb = new com.volytrautils.rusher.util.LanceWebMath.Bounds(x-0.3, y, z-0.3, x+0.3, y+1.8, z+0.3);
            double vx=d(-1,1), vy=d(-1,1), vz=d(-1,1), lead=d(0,5);
            eq("web.candidates", s(com.volytrautils.util.LanceWebMath.candidates(ob, vx, vy, vz, lead, ex, ey, ez, reach)), s(com.volytrautils.rusher.util.LanceWebMath.candidates(pb, vx, vy, vz, lead, ex, ey, ez, reach)));
            boolean cont = rnd.nextBoolean();
            eq("web.capture", s(com.volytrautils.util.LanceWebMath.captureCandidates(ob, vx, vy, vz, lead, ex, ey, ez, reach, cont)), s(com.volytrautils.rusher.util.LanceWebMath.captureCandidates(pb, vx, vy, vz, lead, ex, ey, ez, reach, cont)));
            eq("web.escaping", com.volytrautils.util.LanceWebMath.isEscaping(ob, vx, vy, vz, oweb), com.volytrautils.rusher.util.LanceWebMath.isEscaping(pb, vx, vy, vz, pweb));
            eq("web.current", com.volytrautils.util.LanceWebMath.hasCurrentWebCoverage(ob, oweb), com.volytrautils.rusher.util.LanceWebMath.hasCurrentWebCoverage(pb, pweb));
            eq("web.sustained", com.volytrautils.util.LanceWebMath.hasSustainedWebCoverage(ob, vx, vy, vz, oweb), com.volytrautils.rusher.util.LanceWebMath.hasSustainedWebCoverage(pb, vx, vy, vz, pweb));
        }
        System.out.println("checks=" + checks + " fails=" + fails);
        if (fails > 0) System.exit(1);
    }
}

