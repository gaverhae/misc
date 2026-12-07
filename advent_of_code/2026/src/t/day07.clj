(ns t.day07
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [clojure.walk :refer [postwalk]]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(def p
  (parser
    "S := is-at | is-from | between
     is-at := name <' is at '> num <','> num
     is-from := name <' is '> num <','> num <' from '> name
     between := name <' is between '> name <' and '> name
     name := #'[^ ]+'
     num := #'[-+]?\\d+'"))

(p "A is at 10606,13707")
[:S [:is-at [:name "A"] [:num "10606"] [:num "13707"]]]
(p "B is +17,-161 from A")
[:S [:is-from [:name "B"] [:num "+17"] [:num "-161"] [:name "A"]]]
(p "SHOVEL is between F and C")
[:S [:between [:name "SHOVEL"] [:name "F"] [:name "C"]]]

(defn parse
  [lines]
  (->> lines
       (map (fn [line]
              (match (second (p line))
                [:is-at [:name a] [:num y] [:num x]]
                #_=> [:= [:ref a] [:lit [(->long y) (->long x)]]]
                [:is-from [:name a] [:num dy] [:num dx] [:name b]]
                #_=> [:= [:ref a] [:+ [:ref b] [:lit [(->long dy) (->long dx)]]]]
                [:between [:name a] [:name b] [:name c]]
                #_=> [:= [:ref a] [:div [:+ [:ref b] [:ref c]]]])))))

(defn solve
  [exprs label]
  (let [set-value? (fn [e]
                     (match e
                       [:= [:ref x] [:lit v]] [x v]
                       _ nil))
        step (fn [exprs m]
               (let [m (->> exprs
                            (keep set-value?)
                            (reduce (fn [acc [k v]] (assoc acc k v)) m))
                     exprs (->> exprs
                                (remove set-value?)
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:ref v] (if (contains? m v)
                                                             [:lit (get m v)]
                                                             c)
                                                  _ c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:+ [:lit [ya xa]] [:lit [yb xb]]]
                                                  #_=> [:lit [(+ ya yb) (+ xa xb)]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:div [:lit [y x]]]
                                                  #_=> [:lit [(/ y 2) (/ x 2)]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:= [:lit a] [:+ [:ref r] [:lit b]]]
                                                  #_=> [:= [:ref r] [:- [:lit a] [:lit b]]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:- [:lit [ya xa]] [:lit [yb xb]]]
                                                  #_=> [:lit [(- ya yb) (- xa xb)]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:= [:lit a] [:div [:+ [:ref r] [:lit b]]]]
                                                  #_=> [:= [:ref r] [:- [:mult [:lit a]] [:lit b]]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
												  [:= [:lit a] [:div [:+ [:lit b] [:ref r]]]]
                                                  #_=> [:= [:ref r] [:- [:mult [:lit a]] [:lit b]]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:mult [:lit [y x]]]
                                                  #_=> [:lit [(* 2 y) (* 2 x)]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:= lhs [:+ [:ref r] rhs]] #_=> [:= [:ref r] [:- lhs rhs]]
                                                  [:+ [:+ a [:lit b]] [:lit d]] #_=> [:+ a [:+ [:lit b] [:lit d]]]
                                                  [:= [:lit x] [:div d]] #_=> [:= [:mult [:lit x]] d]
                                                  [:= [:lit x] [:- [:ref r] [:lit y]]] #_=> [:= [:ref r] [:+ [:lit x] [:lit y]]]
                                                  [:= a [:- [:ref r] [:lit x]]] #_=> [:= [:ref r] [:+ [:lit x] a]]
                                                  [:+ [:lit x] [:+ [:lit y] a]] #_=> [:+ [:+ [:lit x] [:lit y]] a]
                                                  [:= a [:+ [:lit x] [:ref r]]] #_=> [:= [:ref r] [:- a [:lit x]]]
                                                  _ #_=> c))))))
                                )]
                 [exprs m]))
        gaussian-step (fn [exprs]
                        (let [to-replace (->> exprs
                                              (remove (fn [r] (and (= [:= [:ref label]] (take 2 r)))))
                                              (filter (fn [r] (and (= := (first r))
                                                                   (= :ref (first (second r))))))
                                              first)]
                          (if to-replace
                            (match to-replace
                              [:= [:ref x] expr] (->> exprs
                                                      (remove #{to-replace})
                                                      (map (fn [e]
                                                             (->> e
                                                                  (postwalk
                                                                    (fn [c]
                                                                      (match c
                                                                        [:ref x] expr
                                                                        _ c))))))))
                            exprs)))]
    (loop [old nil
           [exprs m] [exprs {}]]
      (prn [:exprs exprs])
      (prn [:r m])
      (if (contains? m label)
        (get m label)
        (if (= old exprs)
          (let [exprs (gaussian-step exprs)]
            (if (= exprs old)
              :error
              (recur exprs (step exprs m))))
          (recur exprs (step exprs m)))))))

[:= [:div [:+ [:div [:+ [:ref "QHK"] [:ref "NCVVB"]]] [:ref "SMT"]]] [:+ [:lit [-242 146]] [:ref "QJWHNM"]]]
[:= [:div [:+ [:- [:lit [21376 32564]] [:ref "PC"]] [:ref "PC"]]] [:+ [:lit [-8 -60]] [:ref "MN"]]]
[:= [:+ [:lit [174 -259]] [:ref "JTSHSS"]] [:- [:lit [22688 29752]] [:+ [:lit [-64 181]] [:ref "QNGS"]]]]
[:= [:div [:+ [:ref "RK"] [:- [:lit [23204 28060]] [:ref "KDHTTF"]]]] [:+ [:lit [-2 181]] [:div [:+ [:+ [:lit [186 -58]] [:div [:+ [:ref "GDBR"] [:ref "RFPJPT"]]]] [:ref "WSFG"]]]]]
[:= [:div [:+ [:lit [10835 15843]] [:ref "QNWNF"]]] [:div [:+ [:div [:+ [:ref "KFK"] [:div [:+ [:ref "TVW"] [:ref "FVGBFM"]]]]] [:ref "QNWNF"]]]]
[:= [:+ [:lit [-149 54]] [:div [:+ [:+ [:lit [-144 142]] [:ref "CSCF"]] [:ref "GTDB"]]]] [:div [:+ [:div [:+ [:ref "VSTD"] [:ref "JJVFB"]]] [:div [:+ [:+ [:lit [379 -162]] [:ref "SJWNHK"]] [:ref "DRP"]]]]]]
[:= [:+ [:lit [-65 -143]] [:ref "BVD"]] [:div [:+ [:ref "GRG"] [:+ [:lit [51 61]] [:ref "J"]]]]]
[:= [:div [:+ [:+ [:lit [-155 193]] [:ref "CNWQ"]] [:ref "BVGNTT"]]] [:+ [:lit [276 -134]] [:ref "VK"]]]
[:= [:div [:+ [:ref "FMVV"] [:ref "BQK"]]] [:div [:+ [:+ [:lit [-121 -13]] [:ref "WQJ"]] [:ref "WPRNW"]]]]
[:= [:div [:+ [:ref "QB"] [:div [:+ [:ref "QHGCCM"] [:+ [:lit [27 323]] [:ref "TV"]]]]]] [:div [:+ [:ref "QB"] [:ref "VM"]]]]
[:= [:div [:+ [:ref "WMF"] [:lit [12426 14288]]]] [:div [:+ [:ref "RRSMQ"] [:+ [:lit [-7 -167]] [:ref "NTPTH"]]]]]
[:= [:div [:+ [:ref "VMVDJ"] [:ref "MFVHC"]]] [:div [:+ [:ref "FJFR"] [:ref "HQNBVM"]]]]
[:= [:+ [:lit [33 179]] [:ref "KHQWSN"]] [:div [:+ [:ref "PV"] [:ref "KCHH"]]]]
[:= [:lit [11477 14734]] [:- [:lit [23142 29202]] [:+ [:lit [-64 181]] [:ref "QNGS"]]]]
[:= [:div [:+ [:+ [:lit [394 129]] [:ref "FQHS"]] [:ref "WJNKSG"]]] [:div [:+ [:lit [11478 13831]] [:ref "PK"]]]]
[:= [:div [:+ [:ref "WJCJ"] [:ref "VM"]]] [:div [:+ [:ref "HGDMBD"] [:ref "WJCJ"]]]]
[:= [:lit [12200 14841]] [:+ [:lit [69 -189]] [:div [:+ [:ref "NCVVB"] [:ref "QHK"]]]]]
[:= [:+ [:lit [-109 -86]] [:ref "WMF"]] [:+ [:lit [-109 -86]] [:ref "CTHK"]]]
[:= [:- [:lit [21586 28972]] [:ref "FK"]] [:+ [:lit [193 49]] [:ref "HDRQM"]]]
[:= [:+ [:lit [-119 170]] [:div [:+ [:div [:+ [:ref "J"] [:+ [:lit [-51 -61]] [:ref "GRG"]]]] [:div [:+ [:ref "QWSSF"] [:+ [:lit [72 -219]] [:div [:+ [:ref "JTHP"] [:ref "DWQCPQ"]]]]]]]]] [:div [:+ [:ref "HJMP"] [:ref "MK"]]]]
[:= [:+ [:lit [-31 340]] [:ref "NCS"]] [:+ [:lit [-16 30]] [:div [:+ [:ref "WSNJVC"] [:+ [:lit [47 -243]] [:div [:+ [:ref "GTMH"] [:+ [:lit [-179 36]] [:ref "RHM"]]]]]]]]]
[:= [:ref "X"] [:+ [:lit [-135 -271]] [:div [:+ [:ref "MJDH"] [:+ [:lit [54 35]] [:ref "CS"]]]]]]
[:= [:+ [:lit [-196 -229]] [:ref "TPKRNG"]] [:+ [:lit [-196 -229]] [:ref "TWBPF"]]]
[:= [:+ [:lit [184 274]] [:ref "PCVKQ"]] [:+ [:lit [184 274]] [:ref "DBSP"]]]
[:= [:+ [:lit [108 5]] [:ref "JM"]] [:+ [:lit [176 -37]] [:ref "JVMJ"]]]
[:= [:div [:+ [:+ [:lit [-51 -61]] [:ref "GRG"]] [:ref "SVF"]]] [:+ [:lit [-185 -2]] [:ref "FTHGMJ"]]]
[:= [:div [:+ [:lit [12444 14454]] [:ref "WVGF"]]] [:div [:+ [:- [:lit [24984 29022]] [:ref "NJSWT"]] [:ref "WVGF"]]]]
[:= [:+ [:lit [-29 -153]] [:div [:+ [:ref "SVC"] [:+ [:lit [-65 -143]] [:ref "BVD"]]]]] [:+ [:lit [200 -335]] [:ref "CQHP"]]]
[:= [:lit [12104 14113]] [:+ [:lit [80 7]] [:ref "DK"]]]
[:= [:div [:+ [:ref "SPPD"] [:ref "WFFM"]]] [:div [:+ [:lit [12125 14659]] [:ref "SPPD"]]]]
[:= [:div [:+ [:ref "HGDMBD"] [:+ [:lit [290 106]] [:ref "QFPT"]]]] [:div [:+ [:+ [:lit [290 106]] [:ref "QFPT"]] [:div [:+ [:ref "SQGM"] [:+ [:lit [69 -100]] [:ref "WHKK"]]]]]]]
[:= [:+ [:lit [-115 140]] [:ref "TGFS"]] [:+ [:lit [-5 30]] [:div [:+ [:div [:+ [:ref "DQWPT"] [:div [:+ [:+ [:lit [-54 -35]] [:ref "MJDH"]] [:ref "CS"]]]]] [:+ [:lit [-450 -332]] [:ref "DH"]]]]]]
[:= [:+ [:lit [224 -126]] [:ref "HHPDHQ"]] [:div [:+ [:ref "BQK"] [:ref "FMVV"]]]]
[:= [:+ [:lit [250 103]] [:ref "HTQTP"]] [:+ [:lit [208 -55]] [:ref "MK"]]]
[:= [:div [:+ [:+ [:lit [-379 162]] [:ref "DRP"]] [:ref "SJWNHK"]]] [:div [:+ [:+ [:lit [185 2]] [:ref "CJQS"]] [:ref "FTHGMJ"]]]]
[:= [:div [:+ [:div [:+ [:+ [:lit [-8 82]] [:- [:lit [23736 27668]] [:+ [:lit [8 -82]] [:ref "QVGDB"]]]] [:ref "QVGDB"]]] [:ref "HVQKDQ"]]] [:div [:+ [:ref "HVQKDQ"] [:ref "QTNC"]]]]
[:= [:div [:+ [:ref "DWKNWF"] [:ref "KKN"]]] [:+ [:lit [-100 311]] [:div [:+ [:ref "GWHQSF"] [:+ [:lit [-23 42]] [:ref "KVHBF"]]]]]]
[:= [:+ [:lit [266 -13]] [:ref "NP"]] [:+ [:lit [109 -154]] [:ref "CKDMFB"]]]
[:= [:+ [:lit [134 16]] [:div [:+ [:ref "HWBGW"] [:+ [:lit [362 132]] [:ref "RQQKM"]]]]] [:+ [:lit [134 16]] [:div [:+ [:ref "KSFJB"] [:ref "RT"]]]]]
[:= [:div [:+ [:ref "TDBN"] [:ref "PV"]]] [:div [:+ [:ref "PV"] [:ref "MQGPWG"]]]]
[:= [:+ [:lit [-83 -45]] [:ref "TPKRNG"]] [:+ [:lit [-83 -45]] [:ref "GC"]]]
[:= [:div [:+ [:ref "SW"] [:div [:+ [:ref "QHK"] [:ref "NCVVB"]]]]] [:div [:+ [:div [:+ [:ref "RK"] [:- [:lit [23204 28060]] [:ref "KDHTTF"]]]] [:ref "SW"]]]]
[:= [:+ [:lit [-66 153]] [:ref "JCCN"]] [:+ [:lit [-66 153]] [:ref "RGWWV"]]]
[:= [:div [:+ [:ref "SDGVJ"] [:+ [:lit [-33 -232]] [:ref "JM"]]]] [:div [:+ [:ref "QWSSF"] [:ref "SDGVJ"]]]]
[:= [:div [:+ [:+ [:lit [-159 68]] [:ref "WQMGD"]] [:ref "RHVDDV"]]] [:div [:+ [:ref "JDSR"] [:ref "BS"]]]]
[:= [:div [:+ [:ref "STKHRV"] [:lit [10349 15424]]]] [:div [:+ [:ref "STKHRV"] [:+ [:lit [-85 -247]] [:ref "SG"]]]]]
[:= [:div [:+ [:+ [:lit [138 120]] [:- [:lit [21760 32042]] [:+ [:lit [-138 -120]] [:ref "QJV"]]]] [:ref "QJV"]]] [:+ [:lit [-120 221]] [:ref "JD"]]]
[:= [:+ [:lit [227 -71]] [:ref "WFGBBP"]] [:+ [:lit [205 28]] [:ref "PJV"]]]
[:= [:+ [:lit [-201 36]] [:ref "KHD"]] [:+ [:lit [-98 18]] [:ref "JGW"]]]
[:= [:div [:+ [:lit [12324 14688]] [:ref "VTBC"]]] [:div [:+ [:div [:+ [:ref "SWKDM"] [:ref "BM"]]] [:ref "VTBC"]]]]
[:= [:div [:+ [:ref "JJVFB"] [:ref "VSTD"]]] [:div [:+ [:ref "JD"] [:div [:+ [:ref "GBV"] [:ref "FJ"]]]]]]
[:= [:+ [:lit [186 -58]] [:div [:+ [:ref "GDBR"] [:ref "RFPJPT"]]]] [:+ [:lit [186 -58]] [:div [:+ [:ref "CT"] [:ref "WFGBBP"]]]]]
[:= [:div [:+ [:ref "QDW"] [:ref "NCCQ"]]] [:div [:+ [:ref "FFNTNH"] [:+ [:lit [111 125]] [:ref "NGMHQV"]]]]]
[:= [:+ [:lit [187 -296]] [:div [:+ [:+ [:lit [-148 -231]] [:ref "VDWC"]] [:div [:+ [:ref "NRWN"] [:ref "QBH"]]]]]] [:+ [:lit [187 -296]] [:div [:+ [:+ [:lit [103 336]] [:ref "FS"]] [:ref "TVGFQC"]]]]]
[:= [:div [:+ [:ref "QTHKPW"] [:ref "TPFWH"]]] [:div [:+ [:ref "DKWPWB"] [:ref "TPFWH"]]]]
[:= [:+ [:lit [42 -162]] [:ref "QGTTN"]] [:div [:+ [:ref "RSJSG"] [:lit [11602 14030]]]]]
[:= [:div [:+ [:+ [:lit [-22 99]] [:ref "PJV"]] [:ref "KSSD"]]] [:div [:+ [:- [:lit [23204 28060]] [:ref "KDHTTF"]] [:ref "KDHTTF"]]]]
[:= [:+ [:lit [-179 36]] [:ref "RHM"]] [:div [:+ [:ref "HQNBVM"] [:ref "FJFR"]]]]
[:= [:+ [:lit [328 139]] [:div [:+ [:+ [:lit [76 204]] [:ref "DRD"]] [:ref "SS"]]]] [:div [:+ [:ref "KSFP"] [:div [:+ [:ref "SQGM"] [:+ [:lit [69 -100]] [:ref "WHKK"]]]]]]]
[:= [:div [:+ [:ref "FGNHCK"] [:+ [:lit [-179 36]] [:ref "RHM"]]]] [:div [:+ [:ref "FGNHCK"] [:ref "TWBPF"]]]]
[:= [:div [:+ [:ref "WHKK"] [:+ [:lit [-69 100]] [:ref "SQGM"]]]] [:div [:+ [:+ [:lit [450 332]] [:div [:+ [:ref "DQWPT"] [:div [:+ [:+ [:lit [-54 -35]] [:ref "MJDH"]] [:ref "CS"]]]]]] [:ref "DH"]]]]
[:= [:div [:+ [:ref "RG"] [:ref "JWHG"]]] [:+ [:lit [152 23]] [:ref "DMMRP"]]]
[:= [:+ [:lit [40 95]] [:ref "DKWPWB"]] [:+ [:lit [40 95]] [:ref "HVTFRB"]]]
[:= [:div [:+ [:ref "CG"] [:ref "KR"]]] [:+ [:lit [-130 349]] [:div [:+ [:div [:+ [:ref "RG"] [:ref "JWHG"]]] [:ref "HMCPDJ"]]]]]
[:= [:div [:+ [:ref "JGRPNJ"] [:+ [:lit [78 -4]] [:ref "DRGTF"]]]] [:div [:+ [:div [:+ [:ref "PCVCMT"] [:ref "VRV"]]] [:ref "JGRPNJ"]]]]
[:= [:lit [12554 15154]] [:+ [:lit [150 -325]] [:ref "VHDCS"]]]
[:= [:+ [:lit [-56 -13]] [:ref "DRGTF"]] [:+ [:lit [106 244]] [:div [:+ [:ref "MC"] [:div [:+ [:ref "MDJSR"] [:+ [:lit [-124 -171]] [:ref "JDCK"]]]]]]]]
[:= [:div [:+ [:+ [:lit [394 129]] [:ref "FQHS"]] [:ref "HBMSTP"]]] [:div [:+ [:ref "FJ"] [:ref "GBV"]]]]
[:= [:div [:+ [:ref "NKJJ"] [:div [:+ [:ref "PCVKQ"] [:+ [:lit [-130 -7]] [:div [:+ [:ref "RN"] [:ref "DPCWC"]]]]]]]] [:div [:+ [:+ [:lit [-33 -58]] [:ref "JCC"]] [:ref "NKJJ"]]]]
[:= [:+ [:lit [-33 -58]] [:ref "JCC"]] [:div [:+ [:+ [:lit [168 -275]] [:ref "BCR"]] [:div [:+ [:div [:+ [:+ [:lit [-51 -61]] [:ref "GRG"]] [:ref "SVF"]]] [:ref "CJQS"]]]]]]
[:= [:lit [11501 14613]] [:+ [:lit [127 -22]] [:ref "BVGNTT"]]]
[:= [:div [:+ [:lit [12675 14246]] [:div [:+ [:+ [:lit [-362 -132]] [:ref "HWBGW"]] [:ref "RQQKM"]]]]] [:div [:+ [:ref "KNC"] [:ref "RTHM"]]]]
[:= [:+ [:lit [42 -162]] [:ref "QGTTN"]] [:+ [:lit [57 -128]] [:ref "VDWC"]]]
[:= [:div [:+ [:ref "JWRHM"] [:- [:lit [23384 28706]] [:ref "JWRHM"]]]] [:div [:+ [:+ [:lit [138 261]] [:ref "PJVQT"]] [:ref "CDCHD"]]]]
[:= [:div [:+ [:ref "FVGBFM"] [:ref "TVW"]]] [:div [:+ [:div [:+ [:ref "GTMH"] [:+ [:lit [-179 36]] [:ref "RHM"]]]] [:+ [:lit [-47 243]] [:ref "WSNJVC"]]]]]
[:= [:div [:+ [:ref "VVQWR"] [:lit [12332 14714]]]] [:div [:+ [:ref "VVQWR"] [:ref "CTHK"]]]]
[:= [:div [:+ [:ref "MVK"] [:ref "HR"]]] [:div [:+ [:ref "MVK"] [:ref "NP"]]]]
[:= [:div [:+ [:div [:+ [:ref "MFNBCT"] [:ref "MK"]]] [:+ [:lit [-317 49]] [:- [:lit [23044 29142]] [:+ [:lit [317 -49]] [:div [:+ [:ref "MFNBCT"] [:ref "MK"]]]]]]]] [:+ [:lit [-162 -204]] [:ref "VKJ"]]]
[:= [:+ [:lit [-8 -60]] [:ref "MN"]] [:div [:+ [:ref "RN"] [:ref "DPCWC"]]]]
[:= [:+ [:lit [115 -220]] [:ref "DBSP"]] [:+ [:lit [-107 -170]] [:ref "SG"]]]
[:= [:div [:+ [:ref "KB"] [:+ [:lit [-29 246]] [:ref "FW"]]]] [:div [:+ [:ref "CG"] [:ref "KR"]]]]
[:= [:lit [10826 16042]] [:+ [:lit [92 -19]] [:ref "KWVJ"]]]
[:= [:+ [:lit [-182 -102]] [:div [:+ [:ref "JQGSDS"] [:ref "TJFT"]]]] [:+ [:lit [-48 271]] [:ref "RV"]]]
[:= [:div [:+ [:+ [:lit [-105 8]] [:ref "FW"]] [:+ [:lit [-76 -238]] [:ref "KB"]]]] [:div [:+ [:+ [:lit [306 -197]] [:div [:+ [:+ [:lit [76 204]] [:ref "DRD"]] [:ref "SS"]]]] [:div [:+ [:ref "TSFSCP"] [:ref "QFK"]]]]]]
[:= [:+ [:lit [20 -219]] [:ref "JWHG"]] [:+ [:lit [-45 -362]] [:ref "BVD"]]]
[:= [:div [:+ [:+ [:lit [-82 268]] [:div [:+ [:+ [:lit [23 -42]] [:ref "GWHQSF"]] [:ref "KVHBF"]]]] [:ref "JV"]]] [:div [:+ [:+ [:lit [33 179]] [:ref "KHQWSN"]] [:div [:+ [:ref "KFGC"] [:ref "JDRJRK"]]]]]]
[:= [:div [:+ [:lit [12009 14489]] [:ref "TJD"]]] [:div [:+ [:ref "TJD"] [:div [:+ [:ref "GC"] [:div [:+ [:lit [12301 14529]] [:ref "WFFM"]]]]]]]]
[:= [:+ [:lit [198 -91]] [:ref "HR"]] [:+ [:lit [372 -350]] [:ref "JTSHSS"]]]
[:= [:div [:+ [:ref "MQGPWG"] [:- [:lit [24754 28748]] [:ref "NJSWT"]]]] [:div [:+ [:- [:lit [24262 28262]] [:ref "KTNK"]] [:ref "KTNK"]]]]
[:= [:div [:+ [:ref "PFH"] [:ref "CFBN"]]] [:+ [:lit [5 116]] [:ref "VDCM"]]]
[:= [:div [:+ [:ref "TSNJ"] [:+ [:lit [-155 -228]] [:ref "VDGF"]]]] [:- [:lit [21280 29754]] [:div [:+ [:ref "JCCN"] [:lit [10342 14693]]]]]]
[:= [:+ [:lit [-145 -171]] [:ref "JVMJ"]] [:+ [:lit [-145 -171]] [:ref "KFGC"]]]
[:= [:div [:+ [:+ [:lit [155 228]] [:ref "TSNJ"]] [:ref "VDGF"]]] [:div [:+ [:ref "NVWK"] [:ref "VDBP"]]]]
[:= [:+ [:lit [-178 48]] [:div [:+ [:+ [:lit [76 204]] [:ref "DRD"]] [:ref "SS"]]]] [:+ [:lit [-52 170]] [:ref "TR"]]]
[:= [:+ [:lit [-251 -120]] [:ref "BJS"]] [:div [:+ [:ref "NFQN"] [:+ [:lit [-283 158]] [:ref "PG"]]]]]
[:= [:div [:+ [:+ [:lit [76 204]] [:ref "DRD"]] [:- [:lit [20698 30848]] [:ref "FMRP"]]]] [:div [:+ [:ref "DWFKQ"] [:+ [:lit [16 372]] [:ref "CKKK"]]]]]
[:= [:lit [13794 14880]] [:- [:lit [27242 29528]] [:ref "NFQN"]]]
[:= [:+ [:lit [-82 -80]] [:div [:+ [:+ [:lit [124 171]] [:ref "MDJSR"]] [:ref "JDCK"]]]] [:+ [:lit [19 398]] [:div [:+ [:div [:+ [:ref "PFH"] [:ref "CFBN"]]] [:lit [11326 14287]]]]]]
[:= [:div [:+ [:+ [:lit [-54 -35]] [:ref "MJDH"]] [:ref "CS"]]] [:div [:+ [:ref "RG"] [:+ [:lit [-130 349]] [:div [:+ [:div [:+ [:ref "RG"] [:ref "JWHG"]]] [:ref "HMCPDJ"]]]]]]]
[:= [:div [:+ [:div [:+ [:ref "QHK"] [:ref "NCVVB"]]] [:ref "SMT"]]] [:+ [:lit [-71 208]] [:ref "QCFGJ"]]]
[:= [:div [:+ [:ref "DRD"] [:+ [:lit [-76 -204]] [:- [:lit [20698 30848]] [:ref "FMRP"]]]]] [:div [:+ [:ref "PCVCMT"] [:ref "VRV"]]]]
[:= [:div [:+ [:+ [:lit [179 -174]] [:ref "DTSS"]] [:ref "THPTM"]]] [:div [:+ [:ref "THPTM"] [:ref "QCFGJ"]]]]
[:= [:+ [:lit [229 -182]] [:ref "CQHP"]] [:+ [:lit [-219 -110]] [:ref "TRNT"]]]
[:= [:div [:+ [:div [:+ [:div [:+ [:ref "JSV"] [:ref "RRSMQ"]]] [:div [:+ [:+ [:lit [144 -142]] [:ref "GTDB"]] [:ref "CSCF"]]]]] [:div [:+ [:ref "HBV"] [:ref "RWCD"]]]]] [:+ [:lit [490 -265]] [:ref "QHCFCG"]]]
[:= [:div [:+ [:+ [:lit [-82 268]] [:div [:+ [:+ [:lit [23 -42]] [:ref "GWHQSF"]] [:ref "KVHBF"]]]] [:ref "JV"]]] [:+ [:lit [-2 181]] [:div [:+ [:+ [:lit [186 -58]] [:div [:+ [:ref "GDBR"] [:ref "RFPJPT"]]]] [:ref "WSFG"]]]]]
[:= [:+ [:lit [26 173]] [:ref "HTQTP"]] [:+ [:lit [26 173]] [:ref "QGTR"]]]
[:= [:div [:+ [:ref "GHGGD"] [:lit [11464 14035]]]] [:div [:+ [:ref "KSK"] [:ref "GHGGD"]]]]
[:= [:lit [11773 14231]] [:+ [:lit [223 -10]] [:div [:+ [:ref "KRDJWC"] [:ref "WV"]]]]]
[:= [:div [:+ [:+ [:lit [202 -395]] [:div [:+ [:+ [:lit [81 -140]] [:- [:lit [22690 29234]] [:+ [:lit [-81 140]] [:ref "KJWF"]]]] [:ref "KJWF"]]]] [:ref "KSSD"]]] [:+ [:lit [117 -61]] [:div [:+ [:+ [:lit [-138 -261]] [:ref "CDCHD"]] [:ref "PJVQT"]]]]]
[:= [:div [:+ [:ref "TV"] [:+ [:lit [-27 -323]] [:ref "QHGCCM"]]]] [:+ [:lit [146 -124]] [:ref "BNCCNJ"]]]
[:= [:div [:+ [:+ [:lit [-201 36]] [:ref "KHD"]] [:div [:+ [:ref "KFK"] [:div [:+ [:ref "TVW"] [:ref "FVGBFM"]]]]]]] [:div [:+ [:div [:+ [:+ [:lit [-394 -129]] [:ref "HBMSTP"]] [:ref "FQHS"]]] [:ref "WT"]]]]
[:= [:+ [:lit [179 -174]] [:ref "DTSS"]] [:div [:+ [:ref "MVTB"] [:+ [:lit [117 -41]] [:- [:lit [21180 31814]] [:+ [:lit [-117 41]] [:ref "MVTB"]]]]]]]
[:= [:div [:+ [:ref "SWKDM"] [:ref "BM"]]] [:div [:+ [:div [:+ [:ref "JDSR"] [:ref "BS"]]] [:div [:+ [:+ [:lit [7 167]] [:ref "RRSMQ"]] [:ref "NTPTH"]]]]]]
[:= [:+ [:lit [-136 -68]] [:div [:+ [:ref "QFK"] [:ref "TSFSCP"]]]] [:div [:+ [:ref "PBV"] [:lit [12332 14714]]]]]
[:= [:+ [:lit [6 -118]] [:ref "MC"]] [:+ [:lit [6 -118]] [:ref "QGTR"]]]
[:= [:+ [:lit [224 -126]] [:ref "HHPDHQ"]] [:div [:+ [:ref "QTNC"] [:div [:+ [:ref "QRTMFW"] [:- [:lit [23296 28088]] [:ref "QRTMFW"]]]]]]]
[:= [:+ [:lit [-52 170]] [:ref "TR"]] [:div [:+ [:ref "GDBR"] [:ref "RFPJPT"]]]]
[:= [:- [:lit [23426 29294]] [:ref "TSBRPG"]] [:div [:+ [:ref "WQMGD"] [:+ [:lit [159 -68]] [:ref "RHVDDV"]]]]]
[:= [:+ [:lit [110 79]] [:div [:+ [:+ [:lit [23 -42]] [:ref "GWHQSF"]] [:ref "KVHBF"]]]] [:+ [:lit [58 390]] [:div [:+ [:ref "KSFJB"] [:ref "RT"]]]]]
[:= [:div [:+ [:ref "NRWN"] [:ref "QBH"]]] [:+ [:lit [-241 121]] [:ref "PH"]]]
[:= [:div [:+ [:div [:+ [:ref "KNC"] [:ref "RTHM"]]] [:lit [12444 13651]]]] [:div [:+ [:ref "QTNS"] [:+ [:lit [-298 -282]] [:ref "HWVVGJ"]]]]]
[:= [:+ [:lit [-155 193]] [:ref "CNWQ"]] [:div [:+ [:ref "KRDJWC"] [:ref "WV"]]]]
[:= [:div [:+ [:ref "KKN"] [:ref "DWKNWF"]]] [:+ [:lit [-178 77]] [:ref "VR"]]]
[:= [:div [:+ [:ref "TVW"] [:ref "FVGBFM"]]] [:+ [:lit [-162 -204]] [:ref "VKJ"]]]
[:= [:+ [:lit [197 -11]] [:ref "KTGFK"]] [:+ [:lit [197 -11]] [:ref "QJ"]]]
[:= [:+ [:lit [-136 -68]] [:div [:+ [:ref "QFK"] [:ref "TSFSCP"]]]] [:div [:+ [:ref "GDBGJ"] [:+ [:lit [-91 15]] [:ref "JJR"]]]]]
[:= [:+ [:lit [157 -130]] [:div [:+ [:ref "RWCD"] [:ref "HBV"]]]] [:+ [:lit [-151 43]] [:ref "HJMP"]]]
[:= [:+ [:lit [-272 -9]] [:div [:+ [:ref "QDW"] [:ref "NCCQ"]]]] [:+ [:lit [-178 77]] [:ref "VR"]]]
[:= [:div [:+ [:ref "RGWWV"] [:ref "RQFJSP"]]] [:div [:+ [:ref "RQFJSP"] [:ref "HGMFJJ"]]]]
[:= [:+ [:lit [-54 -607]] [:ref "BCR"]] [:+ [:lit [-222 -332]] [:ref "QJ"]]]
[:= [:+ [:lit [39 -126]] [:div [:+ [:ref "GDBGJ"] [:+ [:lit [-91 15]] [:ref "JJR"]]]]] [:+ [:lit [39 -126]] [:ref "VMVDJ"]]]
[:= [:div [:+ [:ref "HHFM"] [:div [:+ [:ref "JSV"] [:ref "RRSMQ"]]]]] [:div [:+ [:ref "HHFM"] [:+ [:lit [181 213]] [:ref "HSGJK"]]]]]
[:= [:+ [:lit [298 282]] [:ref "QTNS"]] [:- [:lit [25584 28518]] [:ref "HWVVGJ"]]]
[:= [:+ [:lit [16 -9]] [:ref "VK"]] [:+ [:lit [16 -9]] [:ref "CNHKM"]]]
[:= [:div [:+ [:+ [:lit [16 -160]] [:ref "HRPGHS"]] [:+ [:lit [80 7]] [:ref "DK"]]]] [:div [:+ [:ref "WQJ"] [:+ [:lit [121 13]] [:ref "WPRNW"]]]]]
[:= [:+ [:lit [-101 145]] [:ref "HSGJK"]] [:div [:+ [:ref "VDBP"] [:ref "NVWK"]]]]
[:= [:+ [:lit [138 105]] [:ref "KTGFK"]] [:+ [:lit [-89 278]] [:ref "RV"]]]
[:= [:div [:+ [:ref "SQVPN"] [:ref "BBVVP"]]] [:+ [:lit [-219 -110]] [:ref "TRNT"]]]
[:= [:+ [:lit [16 -160]] [:ref "HRPGHS"]] [:+ [:lit [-94 -262]] [:ref "MFVHC"]]]
[:= [:div [:+ [:+ [:lit [394 129]] [:ref "FQHS"]] [:ref "WJNKSG"]]] [:div [:+ [:ref "PK"] [:+ [:lit [33 -382]] [:ref "VDCM"]]]]]
[:= [:div [:+ [:lit [10730 15983]] [:ref "WT"]]] [:+ [:lit [-171 -62]] [:ref "QJWHNM"]]]
[:= [:div [:+ [:ref "SQVPN"] [:ref "BBVVP"]]] [:+ [:lit [-133 39]] [:div [:+ [:ref "DWQCPQ"] [:ref "JTHP"]]]]]
[:= [:div [:+ [:ref "KFGC"] [:ref "JFMPKK"]]] [:div [:+ [:div [:+ [:ref "KSK"] [:div [:+ [:div [:+ [:ref "QTHKPW"] [:ref "TDBN"]]] [:div [:+ [:ref "KHQWSN"] [:+ [:lit [-33 -179]] [:div [:+ [:ref "KFGC"] [:ref "JDRJRK"]]]]]]]]]] [:ref "JFMPKK"]]]]
[:= [:+ [:lit [-129 36]] [:ref "CKDMFB"]] [:+ [:lit [96 73]] [:ref "QHCFCG"]]]
[:= [:div [:+ [:ref "QPBW"] [:ref "HVTFRB"]]] [:div [:+ [:lit [12156 14868]] [:ref "QPBW"]]]]
[:= [:+ [:lit [-93 27]] [:ref "PH"]] [:+ [:lit [-120 -191]] [:- [:lit [23426 29294]] [:ref "TSBRPG"]]]]
[:= [:div [:+ [:ref "FRM"] [:ref "PBQVD"]]] [:div [:+ [:+ [:lit [42 -162]] [:ref "QGTTN"]] [:ref "FRM"]]]]
[:= [:div [:+ [:ref "JRWBCS"] [:+ [:lit [-11 18]] [:- [:lit [21038 29058]] [:+ [:lit [11 -18]] [:ref "JRWBCS"]]]]]] [:div [:+ [:ref "HGMFJJ"] [:div [:+ [:ref "HDRQM"] [:+ [:lit [-193 -49]] [:ref "FK"]]]]]]]
[:= [:div [:+ [:ref "RGNGJ"] [:ref "CT"]]] [:div [:+ [:ref "RGNGJ"] [:ref "CNHKM"]]]]
[:= [:div [:+ [:ref "TGFS"] [:ref "PBQVD"]]] [:div [:+ [:+ [:lit [-111 -125]] [:ref "FFNTNH"]] [:ref "NGMHQV"]]]]
[:= [:div [:+ [:ref "SVC"] [:+ [:lit [-65 -143]] [:ref "BVD"]]]] [:+ [:lit [-31 340]] [:ref "NCS"]]]
[:= [:+ [:lit [150 -325]] [:ref "VHDCS"]] [:+ [:lit [-283 158]] [:ref "PG"]]]
[:= [:+ [:lit [152 23]] [:ref "DMMRP"]] [:div [:+ [:ref "FS"] [:+ [:lit [-103 -336]] [:ref "TVGFQC"]]]]]
[:= [:div [:+ [:lit [10769 15231]] [:ref "RTFJ"]]] [:div [:+ [:ref "RTFJ"] [:ref "JGW"]]]]
[:= [:+ [:lit [92 -19]] [:ref "KWVJ"]] [:div [:+ [:ref "JQGSDS"] [:ref "TJFT"]]]]
[:= [:div [:+ [:+ [:lit [146 -124]] [:ref "BNCCNJ"]] [:ref "PPJFH"]]] [:div [:+ [:ref "BJS"] [:ref "PPJFH"]]]]
[:= [:- [:lit [23678 29048]] [:ref "CKKK"]] [:+ [:lit [-16 -372]] [:ref "DWFKQ"]]]


(defn part1
  [input]
  (solve input "SHOVEL"))

(defn part2
  [input]
  (solve input "X"))

(lib/check
  #_#_[part1 sample] [10185 13797]
  #_#_[part1 puzzle] [15794 14080]
  [part2 puzzle] 0)
